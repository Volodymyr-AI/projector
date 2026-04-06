package com.radicall.radsync.processes.uploader;

import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.CompletedPart;

/**
 *
 * @author Mark
 */
public abstract class S3UploaderEventHandlerAbstract {

    public abstract void onUploadComplete(CompleteMultipartUploadResponse completedUploadResponse);

    public abstract void onUploadFailed(Throwable ex);

    public abstract void onUploadPartComplete(int partNumber, int totalPart, CompletedPart completedPart);

    public abstract void onUploadPartFailed(int partNumber, int totalPart, Throwable ex);

}
