package com.radicall.radsync.processes.cleanup;

import com.radicall.radsync.logging.Log;
import java.util.LinkedList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class SynchronizedCleanupTaskQueue {

    private static LinkedList<CleanupTaskModel> cleanupTaskQueue = new LinkedList<>();

    private static final Lock objLock = new ReentrantLock();

    private static final Log log = new Log(SynchronizedCleanupTaskQueue.class);

    public static boolean addCleanupTask(CleanupTaskModel cleanupTaskModel) {
        synchronized (objLock) {
            if (!cleanupTaskQueue.contains(cleanupTaskModel)) {
                log.info("CleanupTaskModel Model: " + cleanupTaskModel.getStudyInstanceUID() + " has been added to FIFO QUEUE");
                cleanupTaskQueue.add(cleanupTaskModel);
            }
        }
        return true;
    }

    public static CleanupTaskModel getCleanupTask() {
        synchronized (objLock) {
            return cleanupTaskQueue.pop();
        }
    }

    public static boolean isCleanupTaskQueueEmpty() {
        synchronized (objLock) {
            return cleanupTaskQueue.isEmpty();
        }
    }
}
