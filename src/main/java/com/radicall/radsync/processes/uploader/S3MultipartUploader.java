package com.radicall.radsync.processes.uploader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.AbortMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.CompletedMultipartUpload;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadResponse;
import software.amazon.awssdk.services.s3.model.PutObjectTaggingRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.Tag;
import software.amazon.awssdk.services.s3.model.Tagging;
import software.amazon.awssdk.services.s3.model.UploadPartRequest;
import software.amazon.awssdk.services.s3.model.UploadPartResponse;

/**
 *
 * @author Mark
 */
public class S3MultipartUploader extends S3AbstractUploader {

    private S3Client S3CLIENT;

    private final String bucketName;
    private final String accessKeyId;
    private final String acessSecretKey;

    private boolean cancelUpload = false;

    public S3MultipartUploader(
            String bucketName,
            String accessKeyId,
            String acessSecretKey
    ) {
        this.bucketName = bucketName;
        this.accessKeyId = accessKeyId;
        this.acessSecretKey = acessSecretKey;

        S3CLIENT = S3Client.builder()
                .accelerate(true)
                .credentialsProvider(buildCredentials())
                .region(Region.US_WEST_2)
                .build();
    }

    private AwsCredentialsProvider buildCredentials() {
        AwsBasicCredentials basicCredentials = AwsBasicCredentials.create(accessKeyId, acessSecretKey);
        AwsCredentialsProvider credentialProvider = StaticCredentialsProvider.create(basicCredentials);
        if (credentialProvider.resolveCredentials() != null) {
            return credentialProvider;
        }
        return null;
    }

    private CreateMultipartUploadResponse createMultipartUpload(String objectKey) throws SdkClientException {
        CreateMultipartUploadRequest createMultipartUploadRequest = CreateMultipartUploadRequest
                .builder()
                .bucket(this.bucketName)
                .key(objectKey)
                .checksumAlgorithm(CHECKSUM_ALGO)
                .build();

        return this.S3CLIENT.createMultipartUpload(
                createMultipartUploadRequest
        );
    }

    private UploadPartRequest createUploadPartRequest(CreateMultipartUploadResponse createdUpload, String objectKey, int partNumber) {
        return UploadPartRequest
                .builder()
                .partNumber(partNumber)
                .uploadId(createdUpload.uploadId())
                .key(objectKey)
                .bucket(this.bucketName)
                .checksumAlgorithm(CHECKSUM_ALGO)
                .build();

    }

    private CompletedPart createCompletedPart(UploadPartResponse uploadedPart, int partNumber) {
        return CompletedPart
                .builder()
                .partNumber(partNumber)
                .checksumSHA1(uploadedPart.checksumSHA1())
                .eTag(uploadedPart.eTag())
                .build();
    }

    private CompletedMultipartUpload createCompletedMultipartUpload(List<CompletedPart> completedParts) {
        return CompletedMultipartUpload
                .builder()
                .parts(completedParts)
                .build();
    }

    private CompleteMultipartUploadResponse createCompletedMultipartUploadResponse(
            String objectKey,
            CreateMultipartUploadResponse createdUpload,
            CompletedMultipartUpload completedMultipartUpload
    ) throws SdkClientException {
        return S3CLIENT.completeMultipartUpload(
                CompleteMultipartUploadRequest
                        .builder()
                        .bucket(bucketName)
                        .key(objectKey)
                        .uploadId(createdUpload.uploadId())
                        .multipartUpload(completedMultipartUpload)
                        .build());
    }

    private UploadPartResponse uploadPart(
            CreateMultipartUploadResponse createdUpload,
            String objectKey,
            int partNumber,
            RequestBody requestBody
    ) throws IOException, SdkClientException {
        UploadPartRequest uploadPartRequest = createUploadPartRequest(
                createdUpload,
                objectKey,
                partNumber
        );
        return S3CLIENT.uploadPart(
                uploadPartRequest,
                requestBody
        );
    }

    private RequestBody getRequestBody(byte[] buffer, int read) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(buffer, 0, read);
        return RequestBody.fromByteBuffer(byteBuffer);
    }

    @Override
    public void upload(File file, String objectKey) {
        int partNumber = 1;
        int totalParts = (int) (file.length() / CHUNK_SIZE);
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            List<CompletedPart> completedParts = new ArrayList<>();
            CreateMultipartUploadResponse createdUpload = createMultipartUpload(objectKey);
            try (InputStream inputStream = new FileInputStream(file)) {
                byte[] buffer = new byte[CHUNK_SIZE];
                int read = inputStream.read(buffer);
                while (read != -1 && !cancelUpload) {
                    int retries = 0;
                    while (retries < MAX_RETRIES) {
                        try {
                            RequestBody requestBody = getRequestBody(buffer, read);
                            UploadPartResponse uploadedPart;
                            uploadedPart = uploadPart(createdUpload, objectKey, partNumber, requestBody);
                            if (uploadedPart.sdkHttpResponse().isSuccessful()) {
                                CompletedPart part = createCompletedPart(uploadedPart, partNumber);
                                completedParts.add(part);
                                fireUploadPartComplete(partNumber - 1, totalParts, part);
                                sha1.update(buffer, 0, read);
                                read = inputStream.read(buffer);
                                partNumber++;
                            } else {
                                Throwable ex = new Throwable("The part did not upload");
                                fireUploadPartFailed(partNumber, totalParts, ex);
                            }
                            break; // break the retry loop
                        } catch (SdkClientException | IOException ex) {
                            retries++;
                            if (retries < MAX_RETRIES) {
                                fireUploadPartFailed(partNumber, totalParts, ex);
                                try {
                                    Thread.sleep(1000);
                                } catch (InterruptedException ex1) {
                                    // do nothing
                                }
                            } else {
                                abortMultipartUpload(objectKey, createdUpload);
                                if (!cancelUpload) {
                                    fireUploadFailedEvent(ex);
                                    cancelUpload = true;
                                    break;
                                }
                            }
                        }
                    }
                }

            } catch (IOException ex) {
                fireUploadFailedEvent(ex);
            }
            if (!cancelUpload) {
                String fullObjectChecksum = Base64.getEncoder().encodeToString(sha1.digest());
                CompleteMultipartUpload(objectKey, completedParts, createdUpload);
                storeChecksumTag(objectKey, fullObjectChecksum);
            }
        } catch (NoSuchAlgorithmException ex) {
            fireUploadFailedEvent(ex);
        }
    }

    private void abortMultipartUpload(
            String objectKey,
            CreateMultipartUploadResponse createdUpload
    ) {
        AbortMultipartUploadRequest abortRequest;
        abortRequest = AbortMultipartUploadRequest
                .builder()
                .bucket(bucketName)
                .key(objectKey)
                .uploadId(createdUpload.uploadId())
                .build();
        try {
            S3CLIENT.abortMultipartUpload(abortRequest);
        } catch (S3Exception | SdkClientException ex) {
            cancelUpload = true;
            //Throwable cause = ex.getCause();
            fireUploadFailedEvent(ex);
        }
    }

    private void storeChecksumTag(String objectKey, String fullObjectChecksum) {
        Tag checksumTag = Tag.builder().key("fullObjectChecksum")
                .value(fullObjectChecksum)
                .build();
        Tagging tagging = Tagging.builder()
                .tagSet(checksumTag)
                .build();
        S3CLIENT.putObjectTagging(PutObjectTaggingRequest
                .builder()
                .bucket(bucketName)
                .key(objectKey)
                .tagging(tagging)
                .build());
    }

    private void CompleteMultipartUpload(
            String objectKey,
            List<CompletedPart> completedParts,
            CreateMultipartUploadResponse createdUpload
    ) {
        CompletedMultipartUpload completedMultipartUpload;
        CompleteMultipartUploadResponse completedUploadResponse;
        completedMultipartUpload = createCompletedMultipartUpload(
                completedParts
        );
        try {
            completedUploadResponse = this.createCompletedMultipartUploadResponse(
                    objectKey,
                    createdUpload,
                    completedMultipartUpload
            );
            fireUploadCompleteEvent(completedUploadResponse);
        } catch (SdkClientException ex) {
            fireUploadFailedEvent(ex);
        }
    }

}
