package com.radicall.radsync.configuration;

import static com.radicall.radsync.configuration.ConfigurationDefinitions.*;
import com.radicall.radsync.GlobalVariables;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.util.HashMap;
import java.util.List;

/**
 * Centralized class for storing, retrieving, and updating configuration values.
 * Retrieves initial values from the database if it exists, or from an INI file.
 * Caches all values in 2 forms: String (as stored in the database) and Object
 * (as defined in ConfigurationDefinitions), which allows for a much quicker
 * access to the values, but requires centralization in order to avoid invalidation
 * after updates. Therefore all of the configuration properties must be accessed
 * and updated through this class. 
 * @author Ihor
 */

public final class Configuration {
    private static final Log log = new Log(Configuration.class);
    private final ConfigurationDatabase configDatabase = new ConfigurationDatabase();
    private final HashMap<ConfigurationProperty,String> configStringProperties;
    private final HashMap<ConfigurationProperty,Object> configObjectProperties;

    public Configuration() {
        ConfigurationDatabase.createTable();
        boolean newInstall = false;
        // Try to retrieve configuration values form the database
        var databaseConfigValues = configDatabase.getAll();
        // If none exist - retrieve configuration values from the INI file instead
        if (databaseConfigValues.isEmpty()) {
            configStringProperties = initializeNewConfigFromIniFile();
            newInstall = true;
        } else
            configStringProperties = databaseConfigValues;
        // Fill in Object Map
        configObjectProperties = createObjectProperties();
        // If the installation is new: write new values to the database
        if (newInstall)
            writeNewConfigValuesToDatabase();
    }
    
    private HashMap<ConfigurationProperty,String> initializeNewConfigFromIniFile() {
        // Read relevant values from the INI file
        HashMap<ConfigurationProperty,String> newConfigMap = new HashMap<>();
        var iniMap = ConfigurationINIFile.get("Sync");
        for (ConfigurationProperty configProperty : ConfigurationProperty.getAll()) {
            String configPropertyAsString = configProperty.toString();
            if (iniMap.containsKey(configPropertyAsString)) {
                String iniConfigValue = iniMap.get(configPropertyAsString);
                newConfigMap.put(configProperty,iniConfigValue);
            }
        }
        
        AddDefaultValues(newConfigMap);
        return newConfigMap;
    }
    
    private HashMap<ConfigurationProperty,Object> createObjectProperties() {
        HashMap<ConfigurationProperty,Object> newConfigMap = new HashMap<>();
        for (var configProperty : configStringProperties.keySet()) {
            Object propertyAsObject = convertToObject(configProperty);
            newConfigMap.put(configProperty,propertyAsObject);
        }
        return newConfigMap;
    }
    
    public String getString(ConfigurationProperty configProperty) {
        String returnValue = configStringProperties.get(configProperty);
        if (returnValue == null)
            log.warn("Requested config property \"" + configProperty.toString() + "\" does not exist, returning null");
        if (returnValue != null && (returnValue.isEmpty() || returnValue.isBlank()))
            log.warn("Requested config property \"" + configProperty.toString() + "\" is empty");
        if (encryptedPropertiesList.contains(configProperty))
            return securityUtil.decrypt(returnValue);
        else return returnValue;
    }
    
    public Boolean getBoolean(ConfigurationProperty configProperty) {
        return (Boolean)getObject(configProperty);
    }
    
    public Integer getInt(ConfigurationProperty configProperty) {
        return (Integer)getObject(configProperty);
    }
    
    public Long getLong(ConfigurationProperty configProperty) {
        return (Long)getObject(configProperty);
    }
    
    public List<String> getStringList(ConfigurationProperty configProperty) {
        return (List<String>)getObject(configProperty);
    }
    
    private Object getObject(ConfigurationProperty configProperty) {
        Object returnObject = configObjectProperties.get(configProperty);
        if (returnObject == null) 
            log.warn("Requested config property \"" + configProperty.toString() + "\" does not exist, returning null");
        return returnObject;
    }
    
    private Object convertToObject(ConfigurationProperty configProperty) {
        Object returnObject = configStringProperties.get(configProperty);
        if (configPropertyToClassMap.containsKey(configProperty)) {
            Class<?> targetClass = configPropertyToClassMap.get(configProperty);
            var conversionLambda = propertyConversionLambdas.get(targetClass);
            if (conversionLambda == null)
                log.warn("Configuration property \"" + configProperty.toString() + "\" is listed in the PropertyToClassMap but has no associated conversion lambda. Saving as String instead.");
            else
                returnObject = conversionLambda.apply((String)returnObject);
            
        }
        return returnObject;
    }
    
    private void writeNewConfigValuesToDatabase() {
        for (ConfigurationProperty configProperty : ConfigurationProperty.getAll()) {
            // Prioritize Object form over String (important for dates), but
            // do not convert Lists.
            if (configObjectProperties.containsKey(configProperty)
                    && !ConfigurationDefinitions.doNotConvert(configProperty)) {
                var newValue = configObjectProperties.get(configProperty).toString();
                configDatabase.saveConfig(configProperty.toString(), newValue);
                continue;
            }
            if (configStringProperties.containsKey(configProperty)) {
                var newValue = configStringProperties.get(configProperty);
                configDatabase.saveConfig(configProperty.toString(), newValue);
                continue;
            }
        }
    }
    
    public void update(ConfigurationProperty configProperty, Object newValue) {
        String configPropertyAsString = configProperty.toString();
        String newValueAsString = newValue.toString();
        // Update database record (intentionally before string map update for a
        // quicker key check via map instead of a much slower database.hasConfig)
        if (configStringProperties.containsKey(configProperty))
            configDatabase.updateConfig(configPropertyAsString, newValueAsString);
        else configDatabase.saveConfig(configPropertyAsString,newValueAsString);
        // Update string map
        configStringProperties.put(configProperty, newValueAsString);
        // Update object map if needed
        if (configPropertyToClassMap.containsKey(configProperty)) {
            Object newConfigObject = convertToObject(configProperty);
            configObjectProperties.put(configProperty,newConfigObject);
        }
    }
    
    public static Configuration getConfigurationInstance() {
        return GlobalVariables.getConfig();
    }
    
    private static void AddDefaultValues (HashMap<ConfigurationProperty,String> map) {
        // Add install-time values
        long installTimestamp = System.currentTimeMillis();
        String installTimestampAsString = String.valueOf(installTimestamp);
        map.put(ConfigurationProperty.installTimeStamp, installTimestampAsString);
        
        String initialSavePoint = Long.toString(0L);
        if (map.containsKey(ConfigurationProperty.scanStartDate))
            initialSavePoint = map.get(ConfigurationProperty.scanStartDate);
        map.put(ConfigurationProperty.savePoint, initialSavePoint);
        
        // Broken, always set to false
        map.put(ConfigurationProperty.asynchronousUploadEnabled, "false");
        
        AddValueIfEmpty(map, ConfigurationProperty.token, "");
        AddValueIfEmpty(map, ConfigurationProperty.refreshToken, "");
        AddValueIfEmpty(map, ConfigurationProperty.tokenExpirationDate, "-1");
        AddValueIfEmpty(map, ConfigurationProperty.client_id, "21");
        AddValueIfEmpty(map, ConfigurationProperty.client_secret, "reVZwquvoIPfb1AzucttO6K0rTdgrCIGK8l3UPcp");
        AddValueIfEmpty(map, ConfigurationProperty.apiUrl, "https://sync-api.dentalray.com");
        AddValueIfEmpty(map, ConfigurationProperty.bucket, "dentalray-dash-fs-production");
        AddValueIfEmpty(map, ConfigurationProperty.secretAccessKey, "yn/uE7cXjEykYQFsFHf9D5b4RAFCCP+aB9pEZhMnkFKVeZooplNKieEBtgGMNWeU");
        AddValueIfEmpty(map, ConfigurationProperty.accessKeyId, "QzGfyNTiUCa80VgLxRSzdkAgfxAeuvzqphW4+76HAXI=");
        AddValueIfEmpty(map, ConfigurationProperty.isSSLEnabled, "True");
    }
    
    private static void AddValueIfEmpty(HashMap<ConfigurationProperty,String> map, ConfigurationProperty key, String value) {
        if (map.containsKey(key))
            return;
        
        map.put(key, value);
    }
}