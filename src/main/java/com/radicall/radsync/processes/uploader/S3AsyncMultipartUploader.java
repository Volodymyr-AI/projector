package com.radicall.radsync.processes.uploader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.model.AbortMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.CompletedMultipartUpload;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.UploadPartRequest;
import software.amazon.awssdk.services.s3.model.UploadPartResponse;

public class S3AsyncMultipartUploader extends S3AbstractUploader {

    private final S3AsyncClient s3AsyncClient;
    private final String bucketName;
    private final String accessKeyId;
    private final String accessSecretKey;
    private long contentLength;
    private long bytesUploaded = 0;

    private String uploadId;

    public S3AsyncMultipartUploader(
            String bucketName,
            String accessKeyId,
            String accessSecretKey
    ) {
        this.bucketName = bucketName;
        this.accessKeyId = accessKeyId;
        this.accessSecretKey = accessSecretKey;
        s3AsyncClient = S3AsyncClient
                .builder()
                .accelerate(true)
                .credentialsProvider(buildCredentials())
                .region(Region.US_WEST_2)
                .build();
    }

    private AwsCredentialsProvider buildCredentials() {
        AwsBasicCredentials basicCredentials = AwsBasicCredentials.create(accessKeyId, accessSecretKey);
        AwsCredentialsProvider credentialProvider = StaticCredentialsProvider.create(basicCredentials);
        if (credentialProvider.resolveCredentials() != null) {
            return credentialProvider;
        }
        return null;
    }

    public int uploadPart(
            List<CompletableFuture<CompletedPart>> futures,
            List<byte[]> partChecksums,
            byte[] buffer,
            String objectKey,
            int partNumber,
            int totalParts,
            FileInputStream is
    ) throws IOException, NoSuchAlgorithmException {
        int bytesRead = is.read(buffer);
        while (!checkIfNotDoneBelowThreshold(futures, 20)) {
            pause(500);
        }
        CompletableFuture<CompletedPart> future = createCompletablePart(
                futures,
                objectKey,
                partNumber,
                totalParts,
                buffer,
                bytesRead,
                3
        );
        futures.add(future);
        MessageDigest md5Digest = MessageDigest.getInstance("MD5");
        byte[] checksum = md5Digest.digest(buffer);
        partChecksums.add(checksum);
        bytesUploaded += bytesRead;
        partNumber++;
        return partNumber;
    }

    private AsyncRequestBody createRequestBody(
            byte[] buffer,
            int length
    ) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(
                buffer,
                0,
                length
        );
        return AsyncRequestBody
                .fromByteBuffer(byteBuffer);
    }

    private CompletableFuture<CompletedPart> createCompletablePart(
            List<CompletableFuture<CompletedPart>> futures,
            String objectKey,
            int partNumber,
            int totalParts,
            byte[] buffer,
            int length,
            int retries
    ) {
        CompletableFuture<UploadPartResponse> future;
        if (retries == 0) {
            cancelAllUploads(futures);  // cancel all other uploads
            CompletableFuture<CompletedPart> failedFuture = new CompletableFuture<>();
            failedFuture.completeExceptionally(new Exception("Upload part failed after 3 retries."));
            fireUploadPartFailed(partNumber, totalParts, new Exception("Upload part failed after 3 retries."));
            return failedFuture;
        }
        UploadPartRequest request = createUploadPartRequest(partNumber, objectKey);
        AsyncRequestBody requestBody = createRequestBody(
                buffer,
                length
        );
        future = s3AsyncClient.uploadPart(
                request,
                requestBody
        );
        return future.thenApply((UploadPartResponse response) -> {
            CompletedPart completedPart = CompletedPart.builder()
                    .partNumber(partNumber)
                    .eTag(response.eTag())
                    .checksumSHA1(response.checksumSHA1())
                    .build();
            fireUploadPartComplete(partNumber - 1, totalParts - 1, completedPart);
            return completedPart;
        }).exceptionally((Throwable ex) -> {
            fireUploadPartFailed(partNumber, totalParts, ex);
            if (ex instanceof CancellationException || ex instanceof CompletionException) {
                return null;  // end this future exceptionally
            } else if (ex instanceof SdkClientException) {
                cancelAllUploads(futures);  // cancel all other uploads
                return null;  // end this future exceptionally
            } else {
                return createCompletablePart(futures, objectKey, partNumber, totalParts, buffer, length, retries - 1).join();
            }
        });
    }

    private void cancelAllUploads(List<CompletableFuture<CompletedPart>> futures) {
        for (CompletableFuture<CompletedPart> future : futures) {
            if (!future.isDone()) {
                future.cancel(true);  // cancel all pending uploads
            }
        }
    }

    private UploadPartRequest createUploadPartRequest(int partNumber, String objectKey) {
        return UploadPartRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .uploadId(uploadId)
                .partNumber(partNumber)
                .contentLength((long) contentLength)
                .checksumAlgorithm(CHECKSUM_ALGO)
                .build();
    }

    @Override
    public void upload(File file, String objectKey) {
        this.contentLength = file.length();
        int totalParts = (int) Math.ceil((double) contentLength / CHUNK_SIZE);
        List<CompletableFuture<CompletedPart>> futures = new ArrayList<>();
        List<CompletedPart> completedParts = new ArrayList<>();
        int partNumber = 1;
        List<byte[]> partChecksums = new ArrayList<>();
        byte[] buffer = new byte[CHUNK_SIZE];
        if (initMultipartUpload(objectKey)) {
            try {
                FileInputStream is = new FileInputStream(file);
                while (bytesUploaded < contentLength) {
                    partNumber = uploadPart(futures, partChecksums, buffer, objectKey, partNumber, totalParts, is);
                }
                for (CompletableFuture<CompletedPart> future : futures) {
                    CompletedPart partition = future.join();
                    completedParts.add(partition);
                }
                futures.clear();
                completeMultipartUpload(completedParts, objectKey);
            } catch (CompletionException ex) {
                if (ex.getCause() instanceof Exception && ex.getCause().getMessage().equals("Upload part failed after 3 retries.")) {
                    abortMultipartUpload(objectKey); // Abort upload on fatal error
                }
                this.fireUploadFailedEvent(ex);
            } catch (IOException | NoSuchAlgorithmException ex) {
                this.fireUploadFailedEvent(ex);
            }
        }
    }

    private void abortMultipartUpload(String objectKey) {
        AbortMultipartUploadRequest request;
        request = AbortMultipartUploadRequest
                .builder()
                .bucket(bucketName)
                .key(objectKey)
                .uploadId(uploadId)
                .build();
        s3AsyncClient.abortMultipartUpload(
                request
        ).join();
    }

    private boolean checkIfNotDoneBelowThreshold(
            List<CompletableFuture<CompletedPart>> futures,
            int isNotDoneThreshold
    ) {
        int isNotDone = 0;
        for (CompletableFuture<CompletedPart> future : futures) {
            if (!future.isDone()) {
                isNotDone++;
            }
        }
        return isNotDoneThreshold > isNotDone;
    }

    private boolean initMultipartUpload(String objectKey) {
        CreateMultipartUploadRequest request;
        CreateMultipartUploadResponse response;
        request = CreateMultipartUploadRequest
                .builder()
                .bucket(bucketName)
                .key(objectKey)
                .checksumAlgorithm(CHECKSUM_ALGO)
                .build();
        try {
            response = s3AsyncClient
                    .createMultipartUpload(request)
                    .join();
            uploadId = response.uploadId();
            return true;
        } catch (SdkClientException | CompletionException ex) {
            fireUploadFailedEvent(ex);
            return false;
        }
    }

    private void completeMultipartUpload(List<CompletedPart> completedParts, String objectKey) {
        CompleteMultipartUploadRequest request;
        CompleteMultipartUploadResponse response;
        request = CompleteMultipartUploadRequest
                .builder()
                .bucket(bucketName)
                .key(objectKey)
                .uploadId(uploadId)
                .multipartUpload(createCompletedMultipartUpload(completedParts))
                .build();
        response = s3AsyncClient
                .completeMultipartUpload(request)
                .join();
        if (response.sdkHttpResponse().statusCode() == 200) {
            // complete multipart upload success
            fireUploadCompleteEvent(response);
        } else {
            // complete multipart upload failed
            Exception ex = new Exception("Multipart upload failed");
            fireUploadFailedEvent(ex);
        }
    }

    private CompletedMultipartUpload createCompletedMultipartUpload(List<CompletedPart> completedParts) {
        return CompletedMultipartUpload
                .builder()
                .parts(completedParts)
                .build();
    }
}
