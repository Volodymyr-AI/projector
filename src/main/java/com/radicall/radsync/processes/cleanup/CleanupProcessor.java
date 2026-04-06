package com.radicall.radsync.processes.cleanup;

import static com.radicall.radsync.GlobalVariables.getConfig;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.ThreadUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;

/**
 * The CleanupProcessor class is responsible for cleaning up temporary
 * directories and files associated with DICOM studies. It implements the
 * Runnable interface, allowing it to be executed as a thread.
 */
public class CleanupProcessor implements Runnable {
    private static final Log log = new Log(CleanupProcessor.class);

    // Flag to determine if the cleanup processor thread should keep running.
    private boolean isCleanupProcessorRunning = true;

    /**
     * The main run method that is executed when the thread starts.
     */
    @Override
    public void run() {
        log.info("STARTED");
        boolean CleanWatchDirectory = getConfig().getBoolean(ConfigurationProperty.cleanWatchDirectory);
        int wdCleanupStart = getConfig().getInt(ConfigurationProperty.wdCleanupStart);
        String watchDirPath = getConfig().getString(ConfigurationProperty.watchDir);
        Path watchDirectory = Path.of(watchDirPath);
        
        // Continuously check and process cleanup tasks.
        while (isCleanupProcessorRunning) {
            // If there are no cleanup tasks in the queue, post a DICOM queue override.
            if (SynchronizedCleanupTaskQueue.isCleanupTaskQueueEmpty()) {
                // Pause the thread for 3 seconds before checking again.
                ThreadUtil.pause(3000);
                continue;
            }
            // Fetch a cleanup task from the queue.
            CleanupTaskModel taskModel = SynchronizedCleanupTaskQueue.getCleanupTask();
            final String studyInstanceUID = taskModel.getStudyInstanceUID();
            final Path path = Path.of("dicom_assets", studyInstanceUID);
            // Delete the temporary directory and associated files.
            deleteTempDirectory(path);
            int office_id = getConfig().getInt(ConfigurationProperty.officeID);
            final Path zipPath = Path.of("dicom_assets", office_id + "-" + studyInstanceUID + ".zip");
            // Delete the temporary zip file
            deleteFile(zipPath);
            
            //Check if cleanWatchDirectory is enabled and if watchDirectory is valid
            if(CleanWatchDirectory && CheckWD(watchDirPath)){
                LocalDate cutoffDate = LocalDate.now().minusDays(wdCleanupStart);
                DeleteOldDirectories(watchDirectory, cutoffDate);
                log.info("Deleted scans from " + watchDirPath + " before date: " + cutoffDate);
            }
        }
        log.info("STOPPED");
    }

    /**
     * Stops the cleanup processor thread.
     */
    public void stop() {
        isCleanupProcessorRunning = false;
    }

    /**
     * Deletes a specific file. If the deletion is successful, it logs the
     * event; otherwise, it logs an error.
     *
     * @param path The path to the file to be deleted.
     */
    private void deleteFile(Path path) {
        
        if(!path.toFile().exists()){
            log.info("Unable to delete: " + path + ". file does not exist");
            return;
        }
        
        if (path.toFile().delete()) {
            log.info(path + ": deleted");
        } else {
            log.error(path + ": delete failed");
        }
    }

    /**
     * Deletes a temporary directory and all its contents. It first sorts the
     * paths so that the leaf nodes are deleted first, avoiding issues with
     * non-empty directories. If a file or directory fails to delete, it logs
     * the error.
     *
     * @param path The path to the directory to be deleted.
     */
    private void deleteTempDirectory(Path path) {
        try {
            Files.walk(path)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                try {
                    Files.delete(p);
                } catch (IOException e) {
                    log.error(e.getMessage(), e);
                }
            });
            log.info(path.toString() + ": deleted");
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
    }

    private boolean CheckWD(String watchDirPath) {
        return watchDirPath.toUpperCase().contains("DentalRay".toUpperCase());
    }

    private void DeleteOldDirectories(Path watchDirectory, LocalDate cutoffDate) { 
        try {
            // List all files and directories within the specified watchDirectory
            Files.list(watchDirectory).forEach(path -> {
                try {
                    // Check if the current path is a directory
                    if (Files.isDirectory(path)) {
                        // Get the basic attributes of the directory (e.g., creation time)
                        BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
                        // Convert the creation time to LocalDate
                        LocalDate dirDate = LocalDate.ofInstant(attr.creationTime().toInstant(), ZoneId.systemDefault());
                    
                        // If the directory was created before the cutoffDate, delete it
                        if (dirDate.isBefore(cutoffDate)) {
                            deleteTempDirectory(path);
                            log.info("Directory " + path.getFileName() + " deleted.");
                        }
                    } else if (Files.isRegularFile(path)) {
                        // If the path is a regular file and not a directory
                        // Check if the file does not have the .sdx extension
                        if (!path.toString().endsWith(".sdx")) {
                            // Get the basic attributes of the file (e.g., creation time)
                            BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
                            // Convert the creation time to LocalDate
                            LocalDate fileDate = LocalDate.ofInstant(attr.creationTime().toInstant(), ZoneId.systemDefault());
                            // If the file was created before the cutoffDate, delete it
                             if (fileDate.isBefore(cutoffDate)) {
                                Files.delete(path);
                                log.info("File " + path.getFileName() + " deleted.");
                            }
                        }
                    }
                } catch (IOException e) {
                    // Log any errors encountered while processing a file or directory
                    log.error("Error processing path: " + path + " - " + e.getMessage(), e);
                }
            });
        } catch (IOException e) {
            // Log any errors encountered while listing files in the watchDirectory
            log.error("Error listing files in " + watchDirectory + ": " + e.getMessage(), e);
        }
    }
}
