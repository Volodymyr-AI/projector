package com.radicall.radsync.model;

import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.compressor.CompressorTaskModel;
import com.radicall.radsync.processes.compressor.SynchronizedDicomCompressorQueue;
import com.radicall.radsync.database.DicomDatabase;
import com.radicall.radsync.dicom.impl.DicomFilePersistence;
import com.radicall.radsync.dicom.impl.DicomStudyPersistence;
import com.radicall.radsync.enums.ProcessStatus;

import static com.radicall.radsync.GlobalVariables.getConfig;
import static com.radicall.radsync.enums.ProcessStatus.COMPRESSED;
import static com.radicall.radsync.enums.ProcessStatus.COMPRESSING;
import static com.radicall.radsync.enums.ProcessStatus.FAILED;
import static com.radicall.radsync.enums.ProcessStatus.SCANNED;
import static com.radicall.radsync.enums.ProcessStatus.SCANNING;
import static com.radicall.radsync.enums.ProcessStatus.UPLOADING;
import com.radicall.radsync.processes.cleanup.CleanupTaskModel;
import com.radicall.radsync.processes.cleanup.SynchronizedCleanupTaskQueue;
import com.radicall.radsync.processes.coordinator.SerialProcessingCoordinator;
import com.radicall.radsync.processes.dicomaggregator.DicomStudyAggregratorTaskModel;
import com.radicall.radsync.processes.dicomaggregator.SynchronizedDicomStudyAggregratorQueue;
import com.radicall.radsync.processes.uploader.SynchronizedUploaderQueue;
import com.radicall.radsync.processes.uploader.UploaderTaskModel;
import com.radicall.radsync.util.enums.ConfigurationProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 *
 * @author Warren - Work
 */
public class DashboardTableModel {

    private final DicomDatabase dataBase;
    private final Log log = new Log(this.getClass());
    
    private ArrayList<DicomLiteModel> dicomLiteModelList = new ArrayList<>();

    private static final Lock lock = new ReentrantLock();
    private static volatile DashboardTableModel instance;

    public static DashboardTableModel getInstance() {
        DashboardTableModel r = instance;
        if (r == null) {
            lock.lock();
            try {
                // While we were waiting for the lock, another
                r = instance;        // thread may have instantiated the object.
                if (r == null) {
                    r = new DashboardTableModel();
                    instance = r;
                }
            } finally {
                lock.unlock();
            }
        }
        return r;
    }

    private DashboardTableModel() {
        dataBase = new DicomDatabase();
        DicomStudyPersistence.createTable();
        DicomFilePersistence.createTable();
        init();
        processRecovery();
    }

    @Deprecated
    private void processRecovery() {
        log.info("Process Recovery Starting.");
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            switch (uiModel.getProcessStatus()) {
                case SCANNING:
                    //AGGREGATION STARTS
                    SynchronizedDicomStudyAggregratorQueue.addDicomStudyAggregratorTask(new DicomStudyAggregratorTaskModel(System.currentTimeMillis(), uiModel.getStudyInstanceUID(), uiModel.getStudyFileList().size()));
                    log.info("Interrupted Scanning Studies added to Aggregator FIFO QUEUE");
                    break;
                case SCANNED:
                case COMPRESSING: {
                    //Compression Rommences;
                    SynchronizedDicomCompressorQueue.addCompressorTask(new CompressorTaskModel(uiModel.getStudyInstanceUID()));
                    log.info("Scanned/Compressing Studies added to compressor FIFO QUEUE");
                    break;
                }
                case FAILED:
                case COMPRESSED:
                case UPLOADING: {
                    //UPLOAD Recommences;
                    uiModel.setProcessStatus(COMPRESSED);
                    SynchronizedUploaderQueue.addUploaderTask(new UploaderTaskModel(uiModel.getStudyInstanceUID()));
                    log.info("Scanned/Compressing Studies added to Uploader FIFO QUEUE");
                    break;
                }
                case UPLOADED: {
                    final Path studyPath = Paths.get("dicom_assets", uiModel.getStudyInstanceUID());
                    if (Files.exists(studyPath) && Files.isDirectory(studyPath)) {
                        CleanupTaskModel cleanupTask = new CleanupTaskModel(uiModel.getStudyInstanceUID());
        
                        SynchronizedCleanupTaskQueue.addCleanupTask(cleanupTask);
                        log.info("UPLOADED study directory still exists, added to cleanup queue: " + uiModel.getStudyInstanceUID());
                    }
                    break;
                }
                default:
                    break;
            }
        }
    }

    private void init() {
        if (this.dicomLiteModelList.isEmpty()) {
            log.debug("Populating Table.");
            this.dicomLiteModelList = dataBase.generateDicomUiModelsFromDatabase();
            for (DicomLiteModel uiModel : dicomLiteModelList) {
                String studyInstanceUID = uiModel.getStudyInstanceUID();
                ArrayList<String> studyFileList = dataBase.getDicomFileListByStudyInstanceUID(studyInstanceUID);
                ArrayList<String> dicomStudySOPInstanceUidList = dataBase.getDicomSOPInstanceUIDListByStudyInstanceUID(studyInstanceUID);
                uiModel.setStudyFileList(studyFileList);
                uiModel.setDicomStudySOPInstanceUidList(dicomStudySOPInstanceUidList);
            }
        }
    }

    public void updateDicomStudyStatus(String studyInstanceUID, ProcessStatus processStatus) {
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            if (uiModel.getStudyInstanceUID().equals(studyInstanceUID)) {
                uiModel.setProcessStatus(processStatus);
            }
        }
    }

    @Deprecated
    public Boolean updateStudyProcessStatus(String studyInstanceUID, ProcessStatus processStatus) {
        //TODO implement STUDYPROCESS STATUS
        Boolean response = false;
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            if (uiModel.getStudyInstanceUID().equals(studyInstanceUID)) {
                if (!uiModel.getProcessStatus().equals(processStatus)) {
                    response = dataBase.updateStudyProcessStatus(studyInstanceUID, processStatus);
                    uiModel.setProcessStatus(processStatus);
                    return response;
                }
                break;
            }
        }
        return response;
    }

    public Boolean updateStudyProcessStatusWithZipFilePath(String studyInstanceUID, String zipFilePath, ProcessStatus processStatus) {
        //TODO implement STUDYPROCESS STATUS
        Boolean response = false;
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            if (uiModel.getStudyInstanceUID().equals(studyInstanceUID)) {
                if (!uiModel.getProcessStatus().equals(processStatus)) {
                    response = dataBase.updateStudyProcessStatusWithZipFilePath(studyInstanceUID, zipFilePath, processStatus);
                    uiModel.setProcessStatus(processStatus);
                    return response;
                }
                break;
            }
        }
        return response;
    }

    public void addRow(String patientName, String studyInstanceUID, ProcessStatus processStatus) {
        dicomLiteModelList.add(new DicomLiteModel(studyInstanceUID, dataBase.getDicomFileListByStudyInstanceUID(studyInstanceUID), dataBase.getDicomSOPInstanceUIDListByStudyInstanceUID(studyInstanceUID), processStatus, patientName));
    }

    public boolean addDicomFilePath(String studyInstanceUID, String dicomFilePath, String dicomStudySOPInstanceUid) {
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            if (uiModel.getStudyInstanceUID().equals(studyInstanceUID)) {
                uiModel.addStudyFile(dicomFilePath);
                uiModel.addDicomStudySOPInstanceUid(dicomStudySOPInstanceUid);
                return true;
            }
        }
        return false;
    }

    /**
     * Check <i>dicomUiModelList</i> if it contains an element who's
     * studyInstanceUID is equal to the studyInstanceUID parameter.
     *
     * @param studyInstanceUID
     * @return
     */
    @Deprecated
    public boolean containsKey(String studyInstanceUID) {
        if (!dicomLiteModelList.isEmpty()) {
            for (DicomLiteModel uiModel : dicomLiteModelList) {
                String modelStudyInstanceUID = uiModel.getStudyInstanceUID();
                boolean matchStudyInstanceUID = modelStudyInstanceUID.equals(studyInstanceUID);
                if (matchStudyInstanceUID) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @note this method should be defined from the DicomUiModel itself
     * @deprecated
     * @param studyInstanceUID
     * @param dicomFilePath
     * @return
     */
    @Deprecated
    public boolean studyHasDicomFilePath(String studyInstanceUID, String dicomFilePath) {
        if (!dicomLiteModelList.isEmpty()) {
            for (DicomLiteModel uiModel : dicomLiteModelList) {
                boolean matchStudyInstanceUID = uiModel.getStudyInstanceUID().equals(studyInstanceUID);
                boolean studyContainsFile = uiModel.dicomStudyContainsFile(dicomFilePath);
                if (matchStudyInstanceUID && studyContainsFile) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Return a DicomStudy instance from the <i>dicomStudies</i> who's
     * studyInstanceUID is equal to the key parameter.
     *
     * @param studyInstanceUID
     * @return
     */
    public DicomLiteModel getRowByKey(String studyInstanceUID) {
        for (DicomLiteModel uiModel : dicomLiteModelList) {
            if (uiModel.getStudyInstanceUID().equals(studyInstanceUID)) {
                return uiModel;
            }
        }
        return null;
    }
}
