package com.radicall.radsync.processes.compressor;

import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.dicom.impl.DicomStudyPersistence;
import java.io.File;

import static com.radicall.radsync.GlobalVariables.getConfig;
import static com.radicall.radsync.enums.ProcessStatus.COMPRESSED;
import static com.radicall.radsync.enums.ProcessStatus.COMPRESSING;
import static com.radicall.radsync.enums.ProcessStatus.CANCELLED;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.coordinator.SerialProcessingCoordinator;
import com.radicall.radsync.processes.uploader.SynchronizedUploaderQueue;
import com.radicall.radsync.processes.uploader.UploaderTaskModel;
import com.radicall.radsync.restful.DicomAPIClient;
import com.radicall.radsync.util.enums.ConfigurationProperty;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * This class provides event handling for compression tasks. It is responsible
 * for updating the status of a DicomStudy, logging the progress of the
 * compression process, and triggering the upload of the compressed DicomStudy.
 * The class also handles the communication with an API to update the status of
 * the DicomStudy.
 *
 * @author Mark
 */
public class CompressorTaskEventHandler extends CompressorEventHandlerAbstract {

    private final Log log = new Log(CompressorTaskEventHandler.class);
    private final DicomAPIClient api;
    private DicomStudy study;
    private final CompressorTaskModel taskModel;

    /**
     * Constructor for the CompressorTaskEventHandler. It initializes the class
     * with a given CompressorTaskModel, and sets up the DicomStudy associated
     * with the task for compression.
     *
     * @param taskModel The CompressorTaskModel associated with the event
     * handler.
     */
    public CompressorTaskEventHandler(CompressorTaskModel taskModel) {
        this.taskModel = taskModel;
        this.api = new DicomAPIClient();
        this.study = DicomStudyPersistence.get(taskModel.getStudyInstanceUid());
        study.setStatus(COMPRESSING);
        if (updateStudy(study)) {
            log.info(study.getStudyInstanceUID() + " API: status COMPRESSING");
        }
    }

    /**
     * Updates the status of the provided DicomStudy and makes an API request to
     * update the status of the DicomStudy on the API server.
     *
     * @param study The DicomStudy whose status needs to be updated.
     * @return true if the API request was successful; false otherwise.
     */
    private boolean updateStudy(DicomStudy study) {
        if (study.update()) {
            APIResponse response;
            try {
                response = api.put(study);
                if (response.getCode() == 200) {
                    return true;
                }
            } catch (IOException ex) {
                log.error(ex.getMessage(), ex);
            }
        }
        return false;
    }

    /**
     * Handles the event when the compression process is completed. It updates
     * the status of the DicomStudy to COMPRESSED and triggers the upload of the
     * compressed study.
     *
     * @param file The compressed file output.
     */
    @Override
    public void onCompressionComplete(File file) {
        String studyInstanceUID = study.getStudyInstanceUID();
        log.info(studyInstanceUID + ": Complete");
        String zipFilePath = file.getAbsolutePath();
        study.setZipPath(zipFilePath);
        study.setStatus(COMPRESSED);
        boolean isUpdated = updateStudy(study);
        if (isUpdated) {
            log.info(studyInstanceUID + " API: status COMPRESSED");
            uploadStudy(study);
        } else {
            // TODO: add recovery here if we failed to update the Study in the API.
            log.error(studyInstanceUID + " API: status COMPRESSED failed");
        }
    }
    
    /**
     * Handles the event when the compression process created no archive.
     * It updates the status of the DicomStudy to CANCELLED and ends the
     * processing of the study.
     * 
     * @param exception The exception that was the cause of failure.
     */
    @Override
    public void onCompressionFailed(Throwable exception) {
        taskModel.incrementTaskRetryCount();
        String logMessage = "Compression failed (" + taskModel.getTaskRetryCount() + ")";
        if (taskModel.tryRescheduleSelf())
            logMessage += ", scheduling for a retry";
        else {
            log.info(", cancelling study");
            study.setStatus(CANCELLED);
            SerialProcessingCoordinator.deleteFromCoordinator(study);
            log.info("Released studyUID from SerialProcessingCoordinator: " + study.getStudyInstanceUID() + ". Reason:CANCELLED");
        }
        logMessage += " (UID: " + taskModel.getStudyInstanceUid() + ")";
        log.info(logMessage);
    }

    /**
     * Creates an UploaderTaskModel with the studyInstanceUID and zipFilePath of
     * the provided DicomStudy and adds it to the SynchronizedUploaderQueue for
     * further processing.
     *
     * @param study The DicomStudy whose studyInstanceUID and zipFilePath are
     * used to create the UploaderTaskModel.
     */
    private void uploadStudy(DicomStudy study) {
        UploaderTaskModel uploaderTaskModel;
        String studyInstanceUID = study.getStudyInstanceUID();
        String zipFilePath = study.getZipPath();
        uploaderTaskModel = new UploaderTaskModel(studyInstanceUID, zipFilePath);
        SynchronizedUploaderQueue.addUploaderTask(uploaderTaskModel);
    }

    /**
     * Handles the event when a file is successfully added to the compression
     * process. This method is not implemented and is kept silent.
     *
     * @param file The file added to the compression process.
     * @param index The index of the file in the compression process.
     * @param total The total number of files in the compression process.
     */
    @Override
    public void onAddFileSuccess(File file, int index, int total) {
        // Not implemented (keeping it silent)
    }

    /**
     * Handles the event when a file fails to be added to the compression
     * process. This method is not implemented and is kept silent.
     *
     * @param file The file that failed to be added to the compression process.
     * @param index The index of the file in the compression process.
     * @param total The total number of files in the compression process.
     * @param throwable The throwable associated with the failure.
     */
    @Override
    public void onAddFileFailed(File file, int index, int total, Throwable throwable) {
        // Not implemented (keeping it silent)
    }
}
