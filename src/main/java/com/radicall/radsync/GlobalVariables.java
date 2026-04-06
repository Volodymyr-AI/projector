package com.radicall.radsync;

import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.processes.ThreadManager;
import com.radicall.radsync.util.AppProperty;
import java.io.File;
import lombok.Getter;

public class GlobalVariables {
    public static final File CERTIFICATE_FILE = new File("assets\\getdentalray.crt");
    public static AppProperty appProperty;
    private static Configuration config;
    @Getter
    private static ThreadManager threadManager;
    
    public static void initialize() {
        appProperty = new AppProperty();
        config = new Configuration();
        threadManager = new ThreadManager();
    }
    
    public static Configuration getConfig() {
        return config;
    }
}
