package com.radicall.radsync.configuration;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.FileNotFoundException;
import java.util.Map;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.commons.configuration2.INIConfiguration;
import org.apache.commons.configuration2.SubnodeConfiguration;
import org.apache.commons.configuration2.ex.ConfigurationException;

public class ConfigurationINIFile {

    private static final File INI_FILE = new File("Sync.ini");
    private static INIConfiguration iniConfig;


    private static void getINI() {
        iniConfig = new INIConfiguration();
        try (FileReader fileReader = new FileReader(INI_FILE)) {
            iniConfig.read(fileReader);
        } catch (FileNotFoundException ex) {
            Logger.getLogger(ConfigurationINIFile.class.getName()).log(Level.SEVERE, null, ex);
        } catch (ConfigurationException | IOException ex) {
            Logger.getLogger(ConfigurationINIFile.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public static boolean hasProperty(String section, String key) {
        getINI();
        return iniConfig.containsKey(section + "." + key);
    }

    /**
     * get ini properties
     *
     * @return
     */
    public static Map<String, Map<String, String>> get() {
        getINI();
        Map<String, Map<String, String>> iniContents = new HashMap<>();
        iniConfig.getSections().forEach((String section) -> {
            SubnodeConfiguration sectionConfig = iniConfig.getSection(section);
            Map<String, String> iniSection = new HashMap<>();
            sectionConfig.getKeys().forEachRemaining(key -> iniSection.put(key, sectionConfig.getString(key)));
            iniContents.put(section, iniSection);
        });
        return iniContents;
    }

    /**
     * Get ini properties
     *
     * @param section the section name
     * @return
     */
    public static Map<String, String> get(String section) {
        getINI();
        SubnodeConfiguration sectionConfig = iniConfig.getSection(section);
        Map<String, String> iniSection = new HashMap<>();
        sectionConfig.getKeys().forEachRemaining((String key) -> {
            String value = sectionConfig.getString(key);
            iniSection.put(key, value);
        });
        return iniSection;
    }

    public static String get(String section, String key) {
        getINI();
        return iniConfig.getString(section + "." + key);
    }

    public static void add(
            String section,
            String key,
            String value
    ) {
        getINI();
        iniConfig.addProperty(section + "." + key, value);
        saveINI();
    }

    public static void remove(
            String section,
            String key
    ) {
        getINI();
        iniConfig.clearProperty(section + "." + key);
        saveINI();
    }

    public static void update(
            String section,
            String key,
            String value
    ) {
        getINI();
        iniConfig.setProperty(section + "." + key, value);
        saveINI();
    }

    public static void update(String section, Map<String, String> properties) {
        getINI();
        properties.forEach((String key, String value) -> {
            iniConfig.setProperty(section + "." + key, value);
        });
        saveINI();
    }

    private static void saveINI() {
        try (FileWriter fileWriter = new FileWriter(INI_FILE)) {
            iniConfig.write(fileWriter);
            // Update iniConfig with the current state of iniFile
        } catch (ConfigurationException | IOException ex) {
            Logger.getLogger(ConfigurationINIFile.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

}
