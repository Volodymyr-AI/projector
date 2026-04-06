package com.radicall.radsync.processes.uploader;

import java.io.IOException;
import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.dicom.impl.DicomStudyPersistence;

import static com.radicall.radsync.GlobalVariables.getConfig;
import static com.radicall.radsync.enums.ProcessStatus.UPLOADED;
import static com.radicall.radsync.enums.ProcessStatus.UPLOADING;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.cleanup.CleanupTaskModel;
import com.radicall.radsync.processes.cleanup.SynchronizedCleanupTaskQueue;
import com.radicall.radsync.processes.coordinator.SerialProcessingCoordinator;
import com.radicall.radsync.restful.DicomAPIClient;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;

/**
 * This class handles the uploading of DICOM studies to Amazon S3 and performs
 * necessary post-upload processing. It extends the
 * S3UploaderEventHandlerAbstract class to handle different upload events. The
 * UploaderTaskHandler is responsible for updating the study status, managing
 * retries, and triggering post-upload tasks. It utilizes DicomAPIClient to
 * communicate with the DICOM API and various task models and queues for
 * processing.
 *
 * Note: This documentation provides a high-level overview of the class
 * functionality.
 *
 * @author Mark
 */
public class UploaderTaskHandler extends S3UploaderEventHandlerAbstract {

    private final Log log = new Log(UploaderTaskHandler.class);

    private final DicomAPIClient api; // The client for interacting with the DICOM API
    private DicomStudy study; // The DICOM study being uploaded

    /**
     * Constructor for UploaderTaskHandler.
     *
     * @param taskModel The task model containing study information to be
     * uploaded.
     */
    public UploaderTaskHandler(UploaderTaskModel taskModel) {
        // Initialize the DICOM API client
        this.api = new DicomAPIClient();
        // Retrieve the DICOM study using the provided Study Instance UID
        this.study = DicomStudyPersistence.get(taskModel.getStudyInstanceUID());
        // Update the study status to UPLOADING
        study.setStatus(UPLOADING);
        // Attempt to update the study status
        if (study.update()) {
            if (updateAPI(study)) {
                log.info(study.getStudyInstanceUID() + " API: status UPLOADING");
            } else {
                // TODO: [consideration for recovery] failed to update API
            }
        } else {
            // TODO: [consideration for recovery] failed to update database
        }
    }

    /**
     * Updates the status of the provided DICOM study using the DICOM API.
     *
     * @param study The DICOM study to update.
     * @return True if the update was successful, false otherwise.
     */
    private boolean updateAPI(DicomStudy study) {
        try {
            APIResponse response = api.put(study);
            return response.getCode() == 200;
        } catch (IOException ex) {
            String message = study.getStudyInstanceUID() + " API: status " + study.getStatus() + "failed";
            log.error(message, ex);
        }
        return false;
    }

    @Override
    public void onUploadComplete(
            CompleteMultipartUploadResponse completedUploadResponse
    ) {
        final String studyInstanceUID = study.getStudyInstanceUID();
        String objectKey = completedUploadResponse.key();
        // Set the S3 object key in the study and update status to UPLOADED
        study.setS3Object(objectKey);
        study.setStatus(UPLOADED);
        // Attempt to update study status
        if (study.update()) {
            if (updateAPI(study)) {
                log.info(studyInstanceUID + " API: status UPLOADED");

                SerialProcessingCoordinator.deleteFromCoordinator(study);
                log.info("Released studyUID from SerialProcessingCoordinator: " + study.getStudyInstanceUID() + ". Reason:UPLOADED");

                // Initiate study cleanup
                startCleanUpStudy();
            } else {
                // TODO: [consideration for recovery] failed to update API
            }
        } else {
            // Retry the task if status update failed
            requeueTask();
        }
    }

    @Override
    public void onUploadPartComplete(int index, int total, CompletedPart completedPart) {
        // Not implemented (keeping it silent)
    }

    @Override
    public void onUploadPartFailed(int index, int total, Throwable ex) {
        // Not implemented (keeping it silent)
    }

    @Override
    public void onUploadFailed(Throwable ex) {
        log.error("Upload failed: " + ex.getMessage(), ex);
        // Retry the task on upload failure
        requeueTask();
    }

    /**
     * Initiates the study cleanup process by adding a CleanupTaskModel to the
     * cleanup queue.
     */
    private void startCleanUpStudy() {
        CleanupTaskModel cleanupTaskModel;
        String studyInstanceUID = study.getStudyInstanceUID();
        cleanupTaskModel = new CleanupTaskModel(studyInstanceUID);
        SynchronizedCleanupTaskQueue.addCleanupTask(cleanupTaskModel);
    }

    /**
     * Requeues the current task by adding it back to the uploader queue for
     * retrying.
     */
    private void requeueTask() {
        UploaderTaskModel taskModel;
        String studyInstanceUID = study.getStudyInstanceUID();
        log.warn(studyInstanceUID + " worklist: Retrying upload...");
        taskModel = new UploaderTaskModel(studyInstanceUID);
        SynchronizedUploaderQueue.addUploaderTask(taskModel);
    }
}
