package com.radicall.radsync.api.auth;

import static com.radicall.radsync.GlobalVariables.CERTIFICATE_FILE;
import static com.radicall.radsync.GlobalVariables.getConfig;
import static com.radicall.radsync.util.enums.ConfigurationProperty.*;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.apiclient.APIClient;
import com.radicall.radsync.processes.ThreadManager;
import com.radicall.radsync.util.DecodedToken;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Ihor
 */
public class AuthLicense {
    private static final Log log = new Log(AuthLicense.class);
    private static final Object authLockObject = new Object();
    private static boolean doNotRetry = false;
    
    private final APIClient api;
    
    private static final String API_ENDPOINT = "/oauth/token";
    private static final long RETRY_DELAY_MS = 1000 * 60 * 5; // 5 minutes
    private static final int RETRY_MAX_ATTEMPTS = 4;
    private static final long EXPIRY_THRESHOLD_MS = 1000 * 60 * 60 * 3; // 3 hours
    private static final double REAUTH_TIMER_MULT = 0.95;

    public AuthLicense() {
        String apiUrlString = getConfig().getString(apiUrl);
        this.api = new APIClient(apiUrlString, CERTIFICATE_FILE);
    }
    
    public boolean authenticate() {
        String refToken = getConfig().getString(refreshToken);
        if (refToken.isEmpty())
            return APIAuth(getAuthData());
        
        long expiryTimestamp = getConfig().getLong(tokenExpirationDate);
        long expiresIn = expiryTimestamp - System.currentTimeMillis();
        if (expiresIn <= EXPIRY_THRESHOLD_MS)
            return APIAuth(getReauthData());
        
        log.info("Token not expired, no authentication needed");
        scheduleReauth((long)(expiresIn / 1000 * REAUTH_TIMER_MULT));
        return true;
    }
    
    public boolean authenticateWithRetry() {
        boolean success = authenticate();
        int attemptCount = 1;
        while (!success && !doNotRetry && attemptCount < RETRY_MAX_ATTEMPTS) {
            log.info("Authentication failed (" + attemptCount + "). Retrying in 5 minutes.");
            attemptCount++;
            try {
                synchronized (authLockObject) {
                    authLockObject.wait(RETRY_DELAY_MS);
                    if (doNotRetry)
                        return false;
                }
            } catch (InterruptedException ex) {
                return false;
            }
            success = authenticate();
        }
        return success;
    }

    private boolean APIAuth(Map<String, Object> data) {
        AuthLicenseResponse response;
        boolean success = false;
        try {
            response = new AuthLicenseResponse(api.post(API_ENDPOINT, data));
            int code = response.code;
            switch (code) {
                case 200 -> {
                    log.info("Sync Authenticated");
                    updateConfig(response);
                    success = true;
                }
                case 401 -> {
                    log.error("Authentication Error: " + response.error + " (" + response.hint + ")");
                    if (isRefreshTokenExpired(response)) {
                        log.debug("Refresh token has expired, removing it from database");
                        getConfig().update(refreshToken, "");
                    }
                    else
                        doNotRetry = true;
                }
                case 500 -> {
                    log.error("Authentication Error: server returned Critical Error 500");
                }
                default -> {
                    log.debug("Authentication Error: server returned status " + code);
                }
            }
        } catch (UnknownHostException ex) {
            log.warn(ex.getMessage());
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
        return success;
    }
    
    private Map<String, Object> getAuthData() {
        Map<String, Object> data = new HashMap<>();
        data.put("grant_type", "license_credentials");
        data.put("client_id", getConfig().getString(client_id));
        data.put("client_secret", getConfig().getString(client_secret));
        data.put("license", getConfig().getString(licenseKey));
        return data;
    }
    
    private Map<String, Object> getReauthData() {
        log.info("Creating a refresh_token request");
        Map<String, Object> data = new HashMap<>();
        data.put("grant_type", "refresh_token");
        data.put("client_id", getConfig().getString(client_id));
        data.put("client_secret", getConfig().getString(client_secret));
        data.put("refresh_token", getConfig().getString(refreshToken));
        return data;
    }

    private void updateConfig(AuthLicenseResponse response) {
        getConfig().update(token, response.access_token);
        getConfig().update(refreshToken, response.refresh_token);
        long newExpiryTimestamp = System.currentTimeMillis() + response.expires_in * 1000;
        getConfig().update(tokenExpirationDate, newExpiryTimestamp);
        scheduleReauth((long)(response.expires_in * REAUTH_TIMER_MULT));
        try {
            DecodedToken decodedToken = DecodedToken.getDecoded(response.access_token);
            getConfig().update(officeID, Integer.valueOf(decodedToken.sub));
        }
        catch (UnsupportedEncodingException ex) {
            log.error("Malformed token.", ex);
        }
    }
    
    public static void scheduleReauth(long delaySeconds) {
        Runnable task = () -> {
            AuthLicense client = new AuthLicense();
            boolean success = client.authenticateWithRetry();
            if (!success) {
                log.error("Token refresh failed, shutting down");
                ThreadManager.shutdownAll();
                System.exit(2);
            }
        };
        ThreadManager.schedule(task, delaySeconds);
    }
    
    public static void cancelAuth() {
        synchronized (authLockObject) {
            doNotRetry = true;
            authLockObject.notifyAll();
        }
    }
    
    private static boolean isRefreshTokenExpired(AuthLicenseResponse response) {
        return (response.error.contains("invalid_request")
                && (response.error_description.contains("The refresh token is invalid")
                    || response.hint.contains("Token has expired")));
    }
}
