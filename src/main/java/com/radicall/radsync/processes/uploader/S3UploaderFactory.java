package com.radicall.radsync.processes.uploader;
/**
 *
 * @author Mark
 */
public class S3UploaderFactory {

    public static S3AbstractUploader createUploader(
            String bucketName,
            String accessKeyId,
            String accessSecretKey,
            boolean isMultiThreaded
    ) {
        if (isMultiThreaded) {
            return new S3AsyncMultipartUploader(
                    bucketName,
                    accessKeyId,
                    accessSecretKey
            );
        } else {
            return new S3MultipartUploader(
                    bucketName,
                    accessKeyId,
                    accessSecretKey
            );
        }
    }

}
