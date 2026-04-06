package com.radicall.radsync.configuration;

import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.SecurityUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;

/**
 * Static class for configuration definitions: what class a configuration Object
 * should have and how to parse those Objects from a given String.
 * @author Ihor
 */
public final class ConfigurationDefinitions {
    private static final Log log = new Log(ConfigurationDefinitions.class);
    protected static final SecurityUtil securityUtil = new SecurityUtil();
    protected static final HashSet<ConfigurationProperty> encryptedPropertiesList = new HashSet<>(Arrays.asList(
        ConfigurationProperty.accessKeyId,
        ConfigurationProperty.secretAccessKey
    ));
    protected static final HashMap<ConfigurationProperty, Class<?>> configPropertyToClassMap = initPropertyToClassMap();
    protected static final HashMap<Class<?>,Function<String,Object>> propertyConversionLambdas = initPropertyConversionLambdas();
    
    private static final String STRING_ARRAY_SEPARATOR = "\\|";
    
    private static HashMap<ConfigurationProperty, Class<?>> initPropertyToClassMap() {
        HashMap<ConfigurationProperty, Class<?>> newMap = new HashMap<>();
        
        newMap.put(ConfigurationProperty.ignoreSingleSliceDicom, Boolean.class);
        newMap.put(ConfigurationProperty.isSSLEnabled, Boolean.class);
        newMap.put(ConfigurationProperty.asynchronousUploadEnabled, Boolean.class);
        newMap.put(ConfigurationProperty.fileWatcherEnabled, Boolean.class);
        newMap.put(ConfigurationProperty.performScanDateCheck, Boolean.class);
        newMap.put(ConfigurationProperty.cleanWatchDirectory, Boolean.class);
        newMap.put(ConfigurationProperty.performFinalCheck, Boolean.class);
        newMap.put(ConfigurationProperty.serialProcessingEnabled, Boolean.class);
        
        newMap.put(ConfigurationProperty.installTimeStamp, Long.class);
        newMap.put(ConfigurationProperty.savePoint, Long.class);
        newMap.put(ConfigurationProperty.scanStartDate, Long.class);
        newMap.put(ConfigurationProperty.tokenExpirationDate, Long.class);
        
        newMap.put(ConfigurationProperty.userID, Integer.class);
        newMap.put(ConfigurationProperty.officeID, Integer.class);
        newMap.put(ConfigurationProperty.wdCleanupStart, Integer.class);
        newMap.put(ConfigurationProperty.aggregatorDelay, Integer.class);
        newMap.put(ConfigurationProperty.maxParallelStudies, Integer.class);
        
        newMap.put(ConfigurationProperty.modalityBlacklist, List.class);
        newMap.put(ConfigurationProperty.pathBlacklist, List.class);
        newMap.put(ConfigurationProperty.fileExtensionWhitelist, List.class);
        
        return newMap;
    }
    
    private static HashMap<Class<?>,Function<String,Object>> initPropertyConversionLambdas() {
        HashMap<Class<?>,Function<String,Object>> newMap = new HashMap<>();

        newMap.put(Boolean.class, Boolean::valueOf);
        newMap.put(Integer.class, Integer::valueOf);
        newMap.put(Long.class, ConfigurationDefinitions::tryParseLong);
        newMap.put(List.class, ConfigurationDefinitions::parseList);

        return newMap;
    }
    
    private static long tryParseLong(String stringToParse) {
        // Try to read as Long
        try {
            return Long.parseLong(stringToParse);
        } catch (NumberFormatException ex) {
            //log.warn("Unable to convert \"" + stringToParse + "\" to Long. Reading as Date instead.");
        }
        
        // Try to read as Date and return UNIX timestamp
        try {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date date = format.parse(stringToParse);
            return date.getTime();
        } catch (ParseException ex) {
            log.warn("Unable to convert \"" + stringToParse + "\" to Date.");
        }
        
        log.warn("Invalid Long value \"" + stringToParse + "\". Returning Long.MIN_VALUE instead.");
        return Long.MIN_VALUE;
    }
    
    private static List parseList(String stringToParse) {
        String trimmedString = stringToParse.trim();
        if (trimmedString.isEmpty() || trimmedString.isBlank())
            return Collections.EMPTY_LIST;
        
        String[] splitValues = trimmedString.split(STRING_ARRAY_SEPARATOR);
        var modifiableFixedList = Arrays.asList(splitValues);
        var unmodifiableList = Collections.unmodifiableList(modifiableFixedList);
        return unmodifiableList;
    }
    
    protected static boolean doNotConvert(ConfigurationProperty configProperty) {
        boolean configKeyExists = configPropertyToClassMap.containsKey(configProperty);
        if (configKeyExists)
            return configPropertyToClassMap.get(configProperty).equals(List.class);
        else return false;
    }
}
