package com.radicall.radsync.processes.coordinator;

import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.util.enums.ConfigurationProperty;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.radicall.radsync.GlobalVariables.getConfig;

/**
* Coordinates the number of parallel processing of DICOM studies.
* */
public class SerialProcessingCoordinator {

    private static final int MAX_PARALLEL = getConfig().getBoolean(ConfigurationProperty.serialProcessingEnabled)
            ? getConfig().getInt(ConfigurationProperty.maxParallelStudies)
            : Integer.MAX_VALUE;

    private static final Set<String> activeStudyUIDs = ConcurrentHashMap.newKeySet();

    public static boolean tryRegister(String studyUID) {
        if (!getConfig().getBoolean(ConfigurationProperty.serialProcessingEnabled))
            return true;
        if (SerialProcessingCoordinator.isProcessing(studyUID))
            return true;
        if (activeStudyUIDs.size() >= MAX_PARALLEL)
            return false;
        return activeStudyUIDs.add(studyUID);
    }

    public static void unregister(String studyUID) {
        activeStudyUIDs.remove(studyUID);
    }

    public static boolean isProcessing(String studyUID) {
        return activeStudyUIDs.contains(studyUID);
    }

    public static int getCurrentProcessingCount() {
        return activeStudyUIDs.size();
    }

    public static void deleteFromCoordinator(DicomStudy study) {
        if(getConfig().getBoolean(ConfigurationProperty.serialProcessingEnabled)){
            SerialProcessingCoordinator.unregister(study.getStudyInstanceUID());
        }
    }
}
