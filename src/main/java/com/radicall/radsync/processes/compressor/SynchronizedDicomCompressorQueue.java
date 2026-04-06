package com.radicall.radsync.processes.compressor;

import com.radicall.radsync.logging.Log;
import java.util.LinkedList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class SynchronizedDicomCompressorQueue {

    private static final LinkedList<CompressorTaskModel> compressorTaskModelQueue = new LinkedList<>();
    private static final Log log = new Log(SynchronizedDicomCompressorQueue.class);
    private static final Lock objLock = new ReentrantLock();

    public static boolean addCompressorTask(CompressorTaskModel compressorTaskModel) {
        synchronized (objLock) {
            if (!compressorTaskModelQueue.contains(compressorTaskModel)) {
                log.info("CompressorTask Model: " + compressorTaskModel.getStudyInstanceUid() + " has been added to FIFO QUEUE");
                compressorTaskModelQueue.add(compressorTaskModel);
            }
        }
        return true;
    }

    public static CompressorTaskModel getCompressorTask() {
        synchronized (objLock) {
            return compressorTaskModelQueue.pop();
        }
    }

    public static boolean isCompressorTaskModelQueueEmpty() {
        synchronized (objLock) {
            return compressorTaskModelQueue.isEmpty();
        }
    }
}
