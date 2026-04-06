package com.radicall.radsync.processes.dicomaggregator;

import com.radicall.radsync.apiclient.APIResponse;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.processes.compressor.CompressorTaskModel;
import com.radicall.radsync.processes.compressor.SynchronizedDicomCompressorQueue;
import com.radicall.radsync.database.DicomDatabase;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.dicom.impl.DicomStudyPersistence;
import com.radicall.radsync.enums.ProcessStatus;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.coordinator.SerialProcessingCoordinator;
import com.radicall.radsync.restful.DicomAPIClient;
import com.radicall.radsync.util.ThreadUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;

/**
 * This class handles the aggregation of DICOM files associated with a study. It
 * serves as a staging point, waiting for a predetermined time based on the task
 * model before creating the next task and adding it to the respective queue. It
 * is responsible for updating the status of a DicomStudy, triggering the
 * compression of a study, and communicating with an API to update the status of
 * a DicomStudy.
 *
 * @author Warren - Work
 */
public class DicomStudyAggregratorProcessor implements Runnable {

    private boolean isDicomStudyAggregratorProcessor = true;
    private final Log log = new Log(DicomStudyAggregratorProcessor.class);
    private final DicomDatabase dicomDB = new DicomDatabase();

    /**
     * Overridden run method from the Runnable interface. It continuously checks
     * the DicomStudyAggregator queue for tasks and processes them accordingly.
     */
    @Override
    public void run() {
        log.info("STARTED");
        while (isDicomStudyAggregratorProcessor) {
            if (SynchronizedDicomStudyAggregratorQueue.isDicomStudyAggregratorTaskQueueEmpty()) {
                ThreadUtil.pause(3000);
                continue;
            }
            DicomStudyAggregratorTaskModel taskModel = SynchronizedDicomStudyAggregratorQueue.getDicomStudyAggregratorTask();
            if (taskModel == null) {
                ThreadUtil.pause(3000);
                continue;
            }
            log.info("DicomStudyAggregratorProcessor has completed waiting for dicomStudyTask to finish timeout");
            String studyInstanceUID = taskModel.getStudyInstanceUID();
            DicomStudy study = DicomStudyPersistence.get(studyInstanceUID);
            if (dicomDB.getDicomFileListByStudyInstanceUID(taskModel.getStudyInstanceUID()).size() == 1 && ignoreSingleSliceDicom()) {
                study.setStatus(ProcessStatus.CANCELLED);
                study.update();
                SerialProcessingCoordinator.deleteFromCoordinator(study);
            } else {
                study.setStatus(ProcessStatus.SCANNED);
                if (study.update()) {
                    if (createScanAPI(study)) {
                        log.info(studyInstanceUID + " API: scan created");
                        compressStudy(study);
                    } else {
                        // TODO: consideration for recovery
                        log.warn(studyInstanceUID + " API: scan creation failed");
                    }
                }
            }
        }
        log.info("STOPPED");
    }

    private boolean createScanAPI(DicomStudy study) {
        try {
            DicomAPIClient dicomClient = new DicomAPIClient();
            APIResponse response = dicomClient.post(study);
            if (response.getCode() == 200) {
                int worklistId = (int) response.getData().get("worklist");
                study.setWorklistId(worklistId);
                return study.update();
            }
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
        return false;
    }

    /**
     * Creates a CompressorTaskModel with the studyInstanceUID of the provided
     * DicomStudy and adds it to the SynchronizedDicomCompressorQueue for
     * further processing.
     *
     * @param study The DicomStudy whose studyInstanceUID is used to create the
     * CompressorTaskModel.
     */
    private void compressStudy(DicomStudy study) {
        CompressorTaskModel compressorTaskModel;
        compressorTaskModel = new CompressorTaskModel(study.getStudyInstanceUID());
        SynchronizedDicomCompressorQueue.addCompressorTask(compressorTaskModel);
    }

    /**
     * Stops the DicomStudyAggregratorProcessor by setting the
     * isDicomStudyAggregratorProcessor flag to false.
     */
    public void stop() {
        isDicomStudyAggregratorProcessor = false;
    }
    
    private static boolean ignoreSingleSliceDicom() {
        return Configuration.getConfigurationInstance().getBoolean(ConfigurationProperty.ignoreSingleSliceDicom);
    }
}
