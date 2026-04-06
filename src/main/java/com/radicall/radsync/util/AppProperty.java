package com.radicall.radsync.util;

import com.radicall.radsync.SyncService;
import com.radicall.radsync.logging.Log;
import java.io.IOException;
import java.util.Properties;

/**
 *
 * @author Mark
 */
public class AppProperty {
    private static Log log = new Log(AppProperty.class);
    public Properties properties = new Properties();
    
    public static String version;
    public static String artifactId;
    public AppProperty() {
        try {
            properties.load(SyncService.class.getResourceAsStream("/pom.properties"));
            //AppProperty.version = "3.9.4";
            AppProperty.version = properties.getProperty("version");
            AppProperty.artifactId = properties.getProperty("artifactId");
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
    }
}
