package com.radicall.radsync.processes.dicomaggregator;

import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.util.LinkedList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class SynchronizedDicomStudyAggregratorQueue {

    private static final LinkedList<DicomStudyAggregratorTaskModel> dicomStudyAggregratorTaskQueue = new LinkedList<>();
    private static final Lock objLock = new ReentrantLock();
    private static final Log log = new Log(SynchronizedDicomStudyAggregratorQueue.class);

    public static boolean addDicomStudyAggregratorTask(DicomStudyAggregratorTaskModel dicomStudyAggregratorTaskModel) {
        synchronized (objLock) {
            if (!dicomStudyAggregratorTaskQueue.contains(dicomStudyAggregratorTaskModel)) {
                log.info("DicomStudyAggregratorTask Model: " + dicomStudyAggregratorTaskModel.getStudyInstanceUID() + " has been added to FIFO QUEUE");
                dicomStudyAggregratorTaskQueue.add(dicomStudyAggregratorTaskModel);
            }
        }
        return true;
    }

    public static boolean updateDicomStudyAggregatorTask(String studyInstanceUID, long newEvent) {
        synchronized (objLock) {
            for (int i = 0; i < dicomStudyAggregratorTaskQueue.size(); i++) {
                if (dicomStudyAggregratorTaskQueue.get(i).getStudyInstanceUID().equals(studyInstanceUID)) {
                    return dicomStudyAggregratorTaskQueue.get(i).setLastAppendTimeStamp(newEvent);
                }
            }
            return false;
        }
    }

    public static DicomStudyAggregratorTaskModel getDicomStudyAggregratorTask() {
        synchronized (objLock) {
            int aggregatorDelay = Configuration.getConfigurationInstance().getInt(ConfigurationProperty.aggregatorDelay);
            boolean timeElapsed = dicomStudyAggregratorTaskQueue.peek().timeElapsedTrue(System.currentTimeMillis(), aggregatorDelay);
            boolean forImmedietProcessing = dicomStudyAggregratorTaskQueue.peek().dicomForImmediateProcessing();
            if (timeElapsed || forImmedietProcessing) {
                return dicomStudyAggregratorTaskQueue.pop();
            }
            return null;
        }
    }

    public static boolean isDicomStudyAggregratorTaskQueueEmpty() {
        synchronized (objLock) {
            return dicomStudyAggregratorTaskQueue.isEmpty();
        }
    }
}
