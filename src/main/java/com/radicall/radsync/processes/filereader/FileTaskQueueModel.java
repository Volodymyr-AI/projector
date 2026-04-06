package com.radicall.radsync.processes.filereader;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * This class serves as the taskModel for the FileTaskProcessor class
 *
 * @author Warren - Work
 */
public class FileTaskQueueModel {

    private final String filePath;
    private final long creationTimeStamp;
    private boolean forImmediateProcessing = false;
    private String studyInstanceUID;

    public FileTaskQueueModel(String filePath) {
        this.filePath = filePath;
        this.creationTimeStamp = System.currentTimeMillis();
        this.studyInstanceUID = null;
    }

    public FileTaskQueueModel(String filePath, boolean forImmediateProcessing) {
        this.filePath = filePath;
        this.creationTimeStamp = System.currentTimeMillis();
        this.forImmediateProcessing = forImmediateProcessing;
    }

    public boolean isForImmediateProcessing() {
        return forImmediateProcessing;
    }

    /**
     * @return file path
     */
    public Path getFilePath() {
        Path path = Paths.get(filePath);
        return path;
    }

    public boolean timeElapsedTrue(long timeStampInMillisecond, long elapsedInSeconds) {
        return forImmediateProcessing || ((timeStampInMillisecond - creationTimeStamp) / 1000) >= elapsedInSeconds;
    }

    public String getStudInstanceUID() {
        return studyInstanceUID;
    }

    public void setStudInstanceUID(String studyInstanceUID) {
        this.studyInstanceUID = studyInstanceUID;
    }

    public void setForImmediateProcessing(boolean flag) {
        this.forImmediateProcessing = flag;
    }
}
