package com.radicall.radsync.api.auth;

import com.radicall.radsync.GlobalVariables;
import static com.radicall.radsync.GlobalVariables.CERTIFICATE_FILE;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.apiclient.APIClient;
import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author Warren Basal
 */
@Deprecated
public class AuthLogin {
    private final Log log = new Log(AuthLogin.class);
    private final APIClient api;
    private final Configuration config = GlobalVariables.getConfig();
    
    private final long RETRY_DELAY_IN_MILLIS = 1000 * 60 * 5; // 5 minutes
    private final int RETRY_MAX_ATTEMPTS = 4;
    private boolean doNotRetry = false;

    public AuthLogin() {
        String apiUrl = config.getString(ConfigurationProperty.apiUrl);
        this.api = new APIClient(apiUrl, CERTIFICATE_FILE);
    }

    public Map<String, Object> getData() {
        Map<String, Object> data = new HashMap<>();
        data.put("username", this.getUsername());
        data.put("password", this.getPassword());
        return data;
    }
    
    public boolean authenticateWithRetry() {
        boolean success = authenticate();
        int attemptCount = 1;
        while (!success && !doNotRetry && attemptCount < RETRY_MAX_ATTEMPTS) {
            log.info("Authentication failed (" + attemptCount + "). Retrying in 5 minutes.");
            attemptCount++;
            try {
                Thread.sleep(RETRY_DELAY_IN_MILLIS);
            } catch (InterruptedException ex) {
                return false;
            }
            success = authenticate();
        }
        return success;
    }

    public boolean authenticate() {
        APIResponse response;
        boolean forReturn = false;
        try {
            response = api.post("/api/auth/login", getData());
            int code = response.getCode();
            switch (code) {
                case 200 -> {
                    log.info("Sync Authenticated");
                    Map<String, Object> data = response.getData();
                    String token = (String) data.get("token");
                    AuthLoginUser.setToken(token);
                    AuthLoginUser.decodeToken(token);
                    config.update(ConfigurationProperty.token, token);
                    forReturn = true;
                }
                case 401 -> {
                    log.error("Authentication Error: Username or Password is incorrect (User: " + getUsername() + " )");
                    doNotRetry = true;
                }
                case 500 -> {
                    log.error("Authentication Error: server returned Critical Error 500  (User: " + getUsername() + " )");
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
        return forReturn;
    }

    private String getUsername() {
        return config.getString(ConfigurationProperty.username);
    }

    private String getPassword() {
        return config.getString(ConfigurationProperty.password);
    }

}
