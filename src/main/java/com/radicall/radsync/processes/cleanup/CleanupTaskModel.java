package com.radicall.radsync.processes.cleanup;

/**
 *
 * @author Warren - Work
 */
public class CleanupTaskModel {

    private String studyInstanceUID;

    private boolean isDicomForImmediateProcessing = false;

    public CleanupTaskModel(String studyInstanceUID) {
        this.studyInstanceUID = studyInstanceUID;
    }

    public CleanupTaskModel(String studyInstanceUID, boolean isDicomForImmediateProcessing) {
        this.studyInstanceUID = studyInstanceUID;
        this.isDicomForImmediateProcessing = isDicomForImmediateProcessing;
    }

    public String getStudyInstanceUID() {
        return studyInstanceUID;
    }
    
    public void setStudyInstanceUID(String studyInstanceUID) {
        this.studyInstanceUID = studyInstanceUID;
    }

    public boolean dicomForImmediateProcessing() {
        return isDicomForImmediateProcessing;
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof CleanupTaskModel)) {
            return false;
        }
        CleanupTaskModel other = (CleanupTaskModel) o;
        boolean studyInstanceUidEquals = (this.studyInstanceUID == null && other.studyInstanceUID == null)
                || (this.studyInstanceUID != null && this.studyInstanceUID.equals(other.studyInstanceUID));
        return studyInstanceUidEquals;
    }

    @Override
    public int hashCode() {
        int result = 17;

        result = 31 * result * studyInstanceUID.hashCode();

        return result;
    }
}
