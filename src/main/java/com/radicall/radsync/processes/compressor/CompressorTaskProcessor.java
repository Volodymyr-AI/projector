package com.radicall.radsync.processes.compressor;

import static com.radicall.radsync.GlobalVariables.getConfig;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.ThreadUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.File;

/**
 * CompressorTaskProcessor is responsible for handling tasks that compress DICOM
 * files. It continuously polls a synchronized queue for tasks and compresses
 * files when a task is found.
 *
 * @author Warren - Work
 */
public class CompressorTaskProcessor implements Runnable {

    // Logger for the class
    private final Log log = new Log(CompressorTaskProcessor.class);

    // Flag to control the running state of the Runnable
    private boolean isCompressorTaskProcessEnabled = true;

    /**
     * Main loop that fetches tasks and executes them.
     */
    @Override
    public void run() {
        log.info("STARTED");
        // Keep running as long as the process is enabled
        while (isCompressorTaskProcessEnabled) {
            // Check if there are any tasks in the queue
            if (SynchronizedDicomCompressorQueue.isCompressorTaskModelQueueEmpty()) {
                // Pause for a second if the queue is empty
                ThreadUtil.pause(1000);
                continue;
            }

            // Fetch a task from the queue
            CompressorTaskModel taskModel = SynchronizedDicomCompressorQueue.getCompressorTask();
            if (taskModel == null) {
                // Pause for a second if no task is fetched
                ThreadUtil.pause(1000);
                continue;
            }
            
            boolean performFinalCheck = Configuration.getConfigurationInstance().getBoolean(ConfigurationProperty.performFinalCheck);
            if (performFinalCheck)
                taskModel.finalCheck();
            // Prepare the event handlers and compressor
            CompressorTaskEventHandler eventHandler;
            CompressorProgressEventHandler progressEventHandler;
            File zipFile = makeZipFile(taskModel);
            Compressor compressor = new Compressor(zipFile);
            eventHandler = new CompressorTaskEventHandler(taskModel);
            progressEventHandler = new CompressorProgressEventHandler(taskModel);

            // Add event handlers to the compressor
            compressor.addEventHandler(eventHandler);
            compressor.addEventHandler(progressEventHandler);

            // Add files to the compressor
            taskModel.getDicomFilePathList().forEach((String pathname) -> {
                File file = new File(pathname);
                compressor.addFile(file);
            });

            // Perform the compression
            compressor.compress();
        }
        log.info("STOPPED");
    }

    /**
     * Create the ZIP file where the compressed DICOM files will be saved.
     *
     * @param taskModel The task containing the details for compression.
     * @return The file where compressed DICOM files will be stored.
     */
    private File makeZipFile(CompressorTaskModel taskModel) {
        int office_id = getConfig().getInt(ConfigurationProperty.officeID);
        String studyInstanceUid = taskModel.getStudyInstanceUid();
        String filename = office_id + "-" + studyInstanceUid + ".zip";
        String path = System.getProperty("user.dir") + "\\dicom_assets\\" + filename;
        File file = new File(path);

        // Delete the file if it already exists
        if (file.exists()) {
            file.delete();
        }
        return file;
    }

    /**
     * Stops the task processor by setting the control flag to false.
     */
    public void stop() {
        isCompressorTaskProcessEnabled = false;
    }
}
