package com.radicall.radsync.processes.uploader;

import com.radicall.radsync.processes.compressor.CompressorTaskModel;
import com.radicall.radsync.database.DicomDatabase;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.ThreadManager;

/**
 *
 * @author Warren - Work
 */
public class UploaderTaskModel {
    private static final Log log = new Log(UploaderTaskModel.class);
    private static final int MAX_RETRY_COUNT = 3;
    private static final long RETRY_DELAY_SEC = 60 * 10; // 10 minutes

    private final String studyInstanceUID;
    private final String zipFilePath;
    private int retryCount = 1;
    private DicomDatabase dicomDBConnection = new DicomDatabase();

    

    public UploaderTaskModel(String studyInstanceUID) {
        this.studyInstanceUID = studyInstanceUID;
        this.zipFilePath = retrieveZipFilePath();
    }

    public UploaderTaskModel(String studyInstanceUID, String zipFilePath) {
        this.studyInstanceUID = studyInstanceUID;
        this.zipFilePath = zipFilePath;
    }

    public String getStudyInstanceUID() {
        return studyInstanceUID;
    }

    public String getZipFilePath() {
        return zipFilePath;
    }

    private String retrieveZipFilePath() {
        try {
            return dicomDBConnection.getZipByStudyInstanceUID(studyInstanceUID);
        } catch (Exception e) {
            log.error(e.getMessage());
            return null;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof CompressorTaskModel)) {
            return false;
        }
        UploaderTaskModel other = (UploaderTaskModel) o;
        boolean studyInstanceUidEquals = (this.studyInstanceUID == null && other.studyInstanceUID == null)
                || (this.studyInstanceUID != null && this.studyInstanceUID.equals(other.studyInstanceUID));

        boolean zipFilePathEquals = (this.zipFilePath == null && other.zipFilePath == null)
                || (this.zipFilePath != null && this.zipFilePath.equals(other.zipFilePath));

        return zipFilePathEquals && studyInstanceUidEquals;
    }

    @Override
    public int hashCode() {
        int result = 17;

        result = 31 * result * studyInstanceUID.hashCode();
        result = 31 * result * zipFilePath.hashCode();

        return result;
    }
    
    public boolean tryRequeueSelf() {
        retryCount++;
        if (retryCount > MAX_RETRY_COUNT)
            return false;
        
        log.debug("Requeueing task model in 10 minutes: " + studyInstanceUID);
        requeueSelfWithDelay();
        return true;
    }
    
    private void requeueSelfWithDelay() {
        ThreadManager.schedule(this::requeueSelf, RETRY_DELAY_SEC);
    }
    
    private void requeueSelf() {
        SynchronizedUploaderQueue.addUploaderTask(this);
    }
}
