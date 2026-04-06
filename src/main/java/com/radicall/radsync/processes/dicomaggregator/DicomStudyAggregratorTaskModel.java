package com.radicall.radsync.processes.dicomaggregator;

/**
 *
 * @author Warren - Work
 */
public class DicomStudyAggregratorTaskModel {

    private long lastAppendTimeStamp;
    private String studyInstanceUID;
    private int fileCount;
    private boolean isDicomForImmediateProcessing = false;

    public DicomStudyAggregratorTaskModel(long lastAppendTimeStamp, String studyInstanceUID, int fileCount) {
        this.studyInstanceUID = studyInstanceUID;
        this.lastAppendTimeStamp = lastAppendTimeStamp;
        this.fileCount = fileCount;
    }

    public DicomStudyAggregratorTaskModel(long lastAppendTimeStamp, String studyInstanceUID, boolean isDicomForImmediateProcessing) {
        this.studyInstanceUID = studyInstanceUID;
        this.lastAppendTimeStamp = lastAppendTimeStamp;
        this.isDicomForImmediateProcessing = isDicomForImmediateProcessing;
    }

    public DicomStudyAggregratorTaskModel(long lastAppendTimeStamp, String studyInstanceUID, boolean isDicomForImmediateProcessing, int fileCount) {
        this.studyInstanceUID = studyInstanceUID;
        this.lastAppendTimeStamp = lastAppendTimeStamp;
        this.isDicomForImmediateProcessing = isDicomForImmediateProcessing;
        this.fileCount = fileCount;
    }

    public long getLastAppendTimeStamp() {
        return lastAppendTimeStamp;
    }

    public String getStudyInstanceUID() {
        return studyInstanceUID;
    }

    public boolean setLastAppendTimeStamp(long lastAppendTimeStamp) {
        if (this.lastAppendTimeStamp != lastAppendTimeStamp) {
            this.lastAppendTimeStamp = lastAppendTimeStamp;
            return true;
        } else {
            return false;
        }

    }

    public void setStudyInstanceUID(String studyInstanceUID) {
        this.studyInstanceUID = studyInstanceUID;
    }

    public boolean timeElapsedTrue(long timeStampInMillisecond, long elapsedInSeconds) {
        return ((timeStampInMillisecond - lastAppendTimeStamp) / 1000) >= elapsedInSeconds;
    }

    public boolean dicomForImmediateProcessing() {
        return isDicomForImmediateProcessing;
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof DicomStudyAggregratorTaskModel)) {
            return false;
        }
        DicomStudyAggregratorTaskModel other = (DicomStudyAggregratorTaskModel) o;
        boolean studyInstanceUidEquals = (this.studyInstanceUID == null && other.studyInstanceUID == null)
                || (this.studyInstanceUID != null && this.studyInstanceUID.equals(other.studyInstanceUID));
        return this.lastAppendTimeStamp == other.lastAppendTimeStamp && studyInstanceUidEquals;
    }

    @Override
    public int hashCode() {
        int result = 17;

        result = 31 * result * studyInstanceUID.hashCode();
        result = (int) (31 * result * (lastAppendTimeStamp / 937));

        return result;
    }

    public int getFileCount() {
        return fileCount;
    }

    public void setFileCount(int fileCount) {
        this.fileCount = fileCount;
    }
}
