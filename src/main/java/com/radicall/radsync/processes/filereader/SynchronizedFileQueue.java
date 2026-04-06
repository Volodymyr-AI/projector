package com.radicall.radsync.processes.filereader;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * This class serves as the shared queue between FileTaskProcessor and
 * FileWatcher class.
 *
 * @author Warren - Work
 */
public class SynchronizedFileQueue {

    private volatile ConcurrentLinkedQueue<FileTaskQueueModel> fileTaskQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger totalPushCount = new AtomicInteger(0);
    private static volatile SynchronizedFileQueue instance;

    private final Object lock = new Object();

    public static synchronized SynchronizedFileQueue getInstance() {
        if (instance == null) {
            instance = new SynchronizedFileQueue();
        }
        return instance;
    }

    public boolean addFileTaskModel(String filePath) {
        return this.addFileTaskModel(filePath, false);
    }

    /**
     * @todo deal with element type mismatch on fileTaskQueue.contains(filePath)
     *
     * @param filePath
     * @param forImmediateProcessing
     * @return
     */
    @SuppressWarnings("element-type-mismatch")
    public boolean addFileTaskModel(String filePath, boolean forImmediateProcessing) {
        synchronized (lock) {
            if (!fileTaskQueue.contains(filePath)) {
                totalPushCount.incrementAndGet();
                FileTaskQueueModel taskModel = new FileTaskQueueModel(
                        filePath,
                        forImmediateProcessing
                );
                fileTaskQueue.add(taskModel);
                return true;
            }
        }
        return false;
    }

    public boolean isFileTaskQueueEmpty() {
        synchronized (lock){
            return fileTaskQueue.isEmpty();
        }
    }

    public FileTaskQueueModel getFileTaskModel() {
        synchronized (lock) {
            if (fileTaskQueue.peek().timeElapsedTrue(System.currentTimeMillis(), 60)) {
                return fileTaskQueue.poll();
            }
        }
        return null;
    }

    public boolean anyTaskWithNullUID() {
        synchronized (lock) {
            for (FileTaskQueueModel model : fileTaskQueue) {
                if (model.getStudInstanceUID() == null)
                    return true;
            }
            return false;
        }
    }

    public void addFileTaskModel(FileTaskQueueModel model, boolean immediate) {
        synchronized (lock) {
            model.setForImmediateProcessing(immediate);
            fileTaskQueue.add(model);
        }
    }
}
