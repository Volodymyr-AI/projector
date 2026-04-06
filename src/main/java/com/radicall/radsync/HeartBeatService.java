package com.radicall.radsync;

import static com.radicall.radsync.GlobalVariables.CERTIFICATE_FILE;
import static com.radicall.radsync.GlobalVariables.getConfig;
import com.radicall.radsync.apiclient.APIClient;
import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.AppProperty;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author Mark
 */
public class HeartBeatService {
    private static final Log log = new Log(HeartBeatService.class);
    private final APIClient api;

    public HeartBeatService() {
        String apiUrl = Configuration.getConfigurationInstance().getString(ConfigurationProperty.apiUrl);
        this.api = new APIClient(apiUrl, CERTIFICATE_FILE);
    }

    public void sendHeartBeat() {
        try {
            APIResponse response;
            Map<String, Object> data = getData();
            Map<String, String> requestHeaders = Map.of("Authorization",
                    "Bearer " + getConfig().getString(ConfigurationProperty.token)
            );
            response = api.post("/api/heartbeat", data, requestHeaders);
            if (response.getCode() == 200) {
                log.info("Heartbeat success");
            } else {
                log.error(response.getData().toString());
            }
        } catch (SocketTimeoutException | UnknownHostException ex) {
            log.warn("Heartbeat fail: " + ex.toString());
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
    }

    private Map<String, Object> getData() {
        Map<String, Object> data = new HashMap<>();
        data.put("artifactId", AppProperty.artifactId);
        data.put("version", AppProperty.version);
        return data;
    }
}
