package com.radicall.radsync.processes.uploader;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import software.amazon.awssdk.services.s3.model.ChecksumAlgorithm;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.CompletedPart;

/**
 *
 * @author Mark
 */
public abstract class S3AbstractUploader {

    public final int CHUNK_SIZE = 5 * 1024 * 1024;
    public final int MAX_RETRIES = 3;
    public final ChecksumAlgorithm CHECKSUM_ALGO = ChecksumAlgorithm.SHA1;
    private final List<S3UploaderEventHandlerAbstract> listeners = new ArrayList<>();

    public void upload(File file, String objectKey) {
        // do nothing
    }

    public void addListener(S3UploaderEventHandlerAbstract uploaderEventListener) {
        listeners.add(uploaderEventListener);
    }

    public void fireUploadCompleteEvent(
            CompleteMultipartUploadResponse completedUploadResponse
    ) {
        for (S3UploaderEventHandlerAbstract listener : listeners) {
            listener.onUploadComplete(completedUploadResponse);
        }
    }

    public void fireUploadFailedEvent(Throwable ex) {
        for (S3UploaderEventHandlerAbstract listener : listeners) {
            listener.onUploadFailed(ex);
        }
    }

    public void fireUploadPartComplete(int partNumber, int totalParts, CompletedPart completedPart) {
        for (S3UploaderEventHandlerAbstract listener : listeners) {
            listener.onUploadPartComplete(partNumber, (int) totalParts, completedPart);
        }
    }

    public void fireUploadPartFailed(int partNumber, int totalParts, Throwable ex) {
        for (S3UploaderEventHandlerAbstract listener : listeners) {
            listener.onUploadPartFailed(partNumber, (int) totalParts, ex);
        }
    }

    public void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Logger.getLogger(S3AbstractUploader.class.getName())
                    .log(
                            Level.SEVERE,
                            ex.getMessage(),
                            ex
                    );
        }
    }

}