package com.radicall.radsync.processes.uploader;

import com.radicall.radsync.logging.Log;
import java.util.LinkedList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class SynchronizedUploaderQueue {

    private static LinkedList<UploaderTaskModel> uploaderTaskModelQueue = new LinkedList<>();

    private static final Lock objLock = new ReentrantLock();
    private static final Log log = new Log(SynchronizedUploaderQueue.class);
    public static boolean addUploaderTask(UploaderTaskModel uploaderTaskModel) {
        synchronized (objLock) {
            if (!uploaderTaskModelQueue.contains(uploaderTaskModel)) {
                log.info("UploaderTask Model: "+uploaderTaskModel.getStudyInstanceUID()+" has been added to QUEUE");
                uploaderTaskModelQueue.add(uploaderTaskModel);
            }
        }
        return true;
    }

    public static UploaderTaskModel getUploaderTask() {
        synchronized (objLock) {
            return uploaderTaskModelQueue.pop();
        }
    }

    public static boolean isUploaderTaskModelQueueEmpty() {
        synchronized (objLock) {
            return uploaderTaskModelQueue.isEmpty();
        }
    }
}
