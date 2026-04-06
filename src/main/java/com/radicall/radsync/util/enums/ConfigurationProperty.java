package com.radicall.radsync.util.enums;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * @author Ihor
 */
public enum ConfigurationProperty {
    // API and S3
    apiUrl,
    bucket,
    isSSLEnabled,
    accessKeyId,
    secretAccessKey,
    
    // Basics
    watchDir,
    scanStartDate,
    
    // Flags
    ignoreSingleSliceDicom,
    fileWatcherEnabled,
    performScanDateCheck,
    cleanWatchDirectory,
    aggregatorDelay,
    wdCleanupStart,
    performFinalCheck,
    serialProcessingEnabled,
    maxParallelStudies,
    
    // Lists
    modalityBlacklist,
    pathBlacklist,
    fileExtensionWhitelist,
    
    // Auth and Tokens
    licenseKey,
    token,
    refreshToken,
    tokenExpirationDate,
    client_id,
    client_secret,
    userID,
    officeID,
    
    // Timestamps
    installTimeStamp,
    savePoint,
    
    // Broken
    asynchronousUploadEnabled,
    
    // Deprecated
    username,
    password;
    
    // Convenience methods
    private static final Map<String,ConfigurationProperty> elementsMap;
    private static final List<ConfigurationProperty> elementsList;
    static {
        HashMap<String,ConfigurationProperty> newMap = new HashMap<>();
        LinkedList<ConfigurationProperty> newList = new LinkedList<>();
        for (ConfigurationProperty property : values()) {
            newMap.put(property.toString(), property);
            newList.add(property);
        }
        elementsMap = Collections.unmodifiableMap(newMap);
        elementsList = Collections.unmodifiableList(newList);
    }
    /**
     * @param enumName Name of the declared enum constant
     * @return True if a constant with a given name exists, False otherwise
     */
    public static boolean contains(String enumName) {
        return elementsMap.containsKey(enumName);
    }
    
    /**
     * @param enumName Name of the declared enum constant
     * @return ConfigurationProperty with an exactly matching name, or null if a
     * match has not been found
     */
    @Nullable
    public static ConfigurationProperty fromString(String enumName) {
        return elementsMap.getOrDefault(enumName, null);
    }
    
    /**
     * Faster implementation of .values(). Returns a premade unmodifiable map
     * instead of cloning on every call.
     * @return An unmodifiable Collection object containing all of the elements
     * of this enum
     */
    public static Collection<ConfigurationProperty> getAll() {
        return elementsList;
    }
}
