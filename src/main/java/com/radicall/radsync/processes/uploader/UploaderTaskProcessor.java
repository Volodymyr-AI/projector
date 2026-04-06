package com.radicall.radsync.processes.uploader;

import com.radicall.radsync.GlobalVariables;
import com.radicall.radsync.database.DicomDatabase;
import com.radicall.radsync.enums.ProcessStatus;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.model.DashboardTableModel;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import com.radicall.radsync.util.ThreadUtil;
import software.amazon.awssdk.core.exception.SdkClientException;

/**
 *
 * @author Warren - Work
 */
public class UploaderTaskProcessor implements Runnable {
    private final DicomDatabase dicomDB = new DicomDatabase();
    private final Log log = new Log(this.getClass());
    protected List<String> objectKeyResponse = new ArrayList<>();
    private boolean uploaderTaskProcessorIsRunning = true;
    private S3AbstractUploader s3Uploader;
    private final DashboardTableModel tableModel;

    private final String bucketName;
    private final String accessKeyId;
    private final String accessSecretKey;

    public UploaderTaskProcessor() {
        tableModel = DashboardTableModel.getInstance();
        
        var config = GlobalVariables.getConfig();
        bucketName = config.getString(ConfigurationProperty.bucket);
        accessKeyId = config.getString(ConfigurationProperty.accessKeyId);
        accessSecretKey = config.getString(ConfigurationProperty.secretAccessKey);
    }

    @Override
    public void run() {
        log.info("STARTED");
        while (uploaderTaskProcessorIsRunning) {
            if (SynchronizedUploaderQueue.isUploaderTaskModelQueueEmpty()) {
                ThreadUtil.pause(5000);
                continue;
            }
            UploaderTaskModel taskModel = SynchronizedUploaderQueue.getUploaderTask();
            File file = new File(taskModel.getZipFilePath());
            // Cancel the study if archive does not exist for some reason
            if (!file.isFile()) {
                cancelStudy(taskModel);
                continue;
            }
            try {
                String objectKey = "zip/" + file.getName();
                s3Uploader = S3UploaderFactory.createUploader(bucketName, accessKeyId, accessSecretKey, isMultiThreaded());
                s3Uploader.addListener(new UploaderTaskHandler(taskModel));
                s3Uploader.addListener(new UploaderProgressHandler(taskModel));
                s3Uploader.upload(file, objectKey);
            } catch (SdkClientException ex) {
                log.error("Upload failed: " + ex.getMessage());
                taskModel.tryRequeueSelf();
            }
        }
        log.info("STOPPED");
    }

    private boolean isMultiThreaded() {
        return GlobalVariables.getConfig().getBoolean(ConfigurationProperty.asynchronousUploadEnabled);
    }
    
    private void cancelStudy(UploaderTaskModel taskModel) {
        String studyUID = taskModel.getStudyInstanceUID();
        log.warn("Uploader received no zip archive. Cancelling the study " + studyUID);
        updateStatus(
                studyUID,
                ProcessStatus.CANCELLED
        );
    }

    /**
     *
     * @param studyKey
     * @param zipFilePath
     * @param status
     */
    private void updateStatus(
            String studyKey,
            ProcessStatus status
    ) {
        dicomDB.updateStudyProcessStatus(studyKey, status);
        tableModel.updateDicomStudyStatus(studyKey, status);
    }

    public void stop() {
        uploaderTaskProcessorIsRunning = false;
    }
}
