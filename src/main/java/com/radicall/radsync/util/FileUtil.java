package com.radicall.radsync.util;

import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.apache.commons.io.FileUtils;

/**
 *
 * @author Mark
 * @author Ihor
 */
public class FileUtil {
    private static final Log log = new Log(FileUtil.class);
    private static final Configuration config = Configuration.getConfigurationInstance();

    public Optional<String> getExtension(String filename) {
        return Optional.ofNullable(filename)
                .filter(f -> f.contains("."))
                .map(f -> f.substring(filename.lastIndexOf(".") + 1));
    }

    public Optional<String> getExtension(Path path) {
        File file = path.toFile();
        return getExtension(file);
    }

    public Optional<String> getExtension(File file) {
        String fileName = file.getName();
        return getExtension(fileName);
    }
    
    /**
     * Attempts to copy a file from source path to destination path.
     * @param source Source Path
     * @param destination Destination Path
     * @return File object of the destination Path, or null if copy failed or
     * destination Path has no file.
     */
    public static File copyFile(Path source, Path destination) {
        try {
            FileUtils.copyFile(source.toFile(), destination.toFile());
            File destFile = destination.toFile();
            if (destFile.exists()) {
                return destFile;
            }
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
        return null;
    }
    
    /**
     * @param path Path to a file to perform this check on
     * @return Returns true if file has a whitelisted extension (<b>.dcm</b> by
     * default)
     * @author Ihor
     */
    public static boolean isValidExtension(Path path) {
        List<String> allowedExtensions = config.getStringList(ConfigurationProperty.fileExtensionWhitelist);
        String stringPath = path.toString();
        for (String extension : allowedExtensions)
            if (stringPath.endsWith(extension))
                return true;
        return false;
    }

    /**
     * @param path Path to a file to perform this check on
     * @return Returns true if file is not located within a blacklisted directory
     * (see implementation for details)
     * @author Ihor
     */
    public static boolean isValidPath(Path path) {
        List<String> pathsToExclude = config.getStringList(ConfigurationProperty.pathBlacklist);
        String stringPath = path.toString();
        for (String pathToExclude : pathsToExclude)
            if (stringPath.contains(pathToExclude)) 
                return false;
        return true;
    }
    
    /**
     * *
     * File Lock checking method. Determines if a file is being written by
     * another application
     *
     * @param path
     * @return Boolean value. True = File is completed. False = File is being
     * written
     * @author Mark
     */
    public static boolean isCompletelyWritten(String path) {
        File file = new File(path);
        boolean isWritten = false;
        WinNT.HANDLE hnd = Kernel32.INSTANCE.CreateFile(
                file.getAbsolutePath(),
                WinNT.GENERIC_READ,
                WinNT.FILE_SHARE_READ,
                null,
                WinNT.OPEN_EXISTING,
                WinNT.FILE_ATTRIBUTE_NORMAL,
                null);
        if (hnd != Kernel32.INVALID_HANDLE_VALUE) {
            Kernel32.INSTANCE.CloseHandle(hnd);
            isWritten = true;
        }
        return isWritten;
    }
    
    /**
     * Builds a destination path for a file to be copied to. The resulting path
     * is built using the following template:
     * "<b>%1% \ dicom_assets \ %2% \ %3%</b>", where
     * <b>%1%</b> is Sync working directory,
     * <b>%2%</b> is Study UID,
     * <b>%3%</b> is a full path of the original file with the part up-to-and-including
     * watch directory being removed
     * 
     * @param path Path of the original file
     * @param studyInstanceUID Study UID
     * @return Path within Sync working directory
     * @author Ihor
     */
    public static Path buildDestinationPath(Path path, String studyInstanceUID) {
        String rootPath = buildDicomAssetsSubfolderPath(studyInstanceUID);
        String mirrorPath = "\\" + path.subpath(getWatchDirectory().getNameCount(), path.getNameCount());
        Path destPath = Path.of(rootPath + mirrorPath);
        return destPath;
    }
    
    public static String buildDicomAssetsSubfolderPath(String studyInstanceUID) {
        return System.getProperty("user.dir") + "\\dicom_assets\\" + studyInstanceUID;
    }
    
    public static Path getWatchDirectory() {
        return Paths.get(config.getString(ConfigurationProperty.watchDir));
    }
}
