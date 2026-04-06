package com.radicall.radsync.processes.uploader;

import com.radicall.radsync.logging.Log;
import java.io.File;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.CompletedPart;

/**
 *
 * @author Mark
 */
public class UploaderProgressHandler extends S3UploaderEventHandlerAbstract {

    private Log log = new Log(UploaderProgressHandler.class);
    private final String studyInstanceUID;
    private int totalCompletedParts = 0;

    public UploaderProgressHandler(UploaderTaskModel taskModel) {
        this.studyInstanceUID = taskModel.getStudyInstanceUID();
        String fileName = new File(taskModel.getZipFilePath()).getName();
        log.debug(studyInstanceUID + ": uploading " + fileName);
    }

    @Override
    public void onUploadPartComplete(int part, int total, CompletedPart completedPart) {
        log.debug(studyInstanceUID + "[" + totalCompletedParts + "/" + total + "]: complete");
        totalCompletedParts++;
    }

    @Override
    public void onUploadPartFailed(int part, int total, Throwable ex) {
        if (ex != null) {
            log.error(studyInstanceUID + "[" + totalCompletedParts + "/" + total + "]: failed", ex);
        }
    }

    @Override
    public void onUploadComplete(CompleteMultipartUploadResponse completedUploadResponse) {
        log.warn("onUploadComplete not used");
    }

    @Override
    public void onUploadFailed(Throwable ex) {
        log.warn("onUploadFailed not used");
    }

}
