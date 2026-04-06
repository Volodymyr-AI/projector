package com.radicall.radsync.processes.filereader;

import java.io.IOException;
import java.nio.file.Paths;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.dicom.DicomFile;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.dicom.DicomStudyMeta;
import com.radicall.radsync.dicom.impl.DicomFilePersistence;
import com.radicall.radsync.dicom.impl.DicomStudyPersistence;
import com.radicall.radsync.enums.ProcessStatus;
import com.radicall.radsync.processes.coordinator.SerialProcessingCoordinator;
import com.radicall.radsync.processes.dicomaggregator.DicomStudyAggregratorTaskModel;
import com.radicall.radsync.processes.dicomaggregator.SynchronizedDicomStudyAggregratorQueue;

import static com.radicall.radsync.GlobalVariables.getConfig;
import static com.radicall.radsync.enums.ProcessStatus.SCANNING;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.model.DashboardTableModel;
import com.radicall.radsync.util.DateTimeUtil;
import com.radicall.radsync.util.FileUtil;
import com.radicall.radsync.util.ThreadUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import lombok.ToString;

import java.nio.file.Path;
import java.io.File;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Date;

/**
 * The FileTaskProcessor class is responsible for processing DICOM files that
 * are placed in a designated directory (watchDir). The class implements the
 * Runnable interface to allow processing in a separate thread.
 *
 * The class reads the DICOM files from the specified watchDir, checks if the
 * files are not being written to, and then processes them. The processing
 * includes parsing the DICOM file, copying it to a specific location, and
 * storing it in a database. The class supports handling both new and existing
 * studies.
 *
 * Additionally, the class provides functionality to check the file extension
 * and whether a file is locked (being written to). It also provides methods for
 * stopping the file reader and adding tasks to the Dicom Study Aggregator
 * queue.
 */
public class FileTaskProcessor implements Runnable {
    private static final Log log = new Log(FileTaskProcessor.class);
    private boolean fileReaderIsRunning = true;
    private final DashboardTableModel tableModel = DashboardTableModel.getInstance();

    /**
     * The main method that runs in the separate thread. Continuously checks the
     * synchronized file queue for new tasks and processes them.
     */
    @Override
    public void run() {
        log.info("STARTED");
        SynchronizedFileQueue synchronizedFileQueue = SynchronizedFileQueue.getInstance();
        while (fileReaderIsRunning) {
            if (synchronizedFileQueue.isFileTaskQueueEmpty()) {
                ThreadUtil.pause(1000);
                continue;
            }
            FileTaskQueueModel taskModel = synchronizedFileQueue.getFileTaskModel();
            if (taskModel == null) {
                ThreadUtil.pause(1000);
                continue;
            }
            
            // Confirm that Path does not contain blacklisted subfolders
            Path path = taskModel.getFilePath();
            if (!FileUtil.isValidPath(path)) {
                //log.warn(path.toString() + " ignored: is excluded via path exclusion,");
                continue;
            }
			
            if (!FileUtil.isValidExtension(path)) {
                //log.warn(path.toString() + " ignored: invalid extension.");
                continue;
            }
            
            // Confirm that Path is not stored in the database already
            if (DicomFilePersistence.exists(path.toString()))
                continue;
            
            // Confirm that Path points to an existing File
            File file = path.toFile();
            if (!file.isFile())
                continue;

            String studyUID = taskModel.getStudInstanceUID();
            if (studyUID != null) {
                if (!SerialProcessingCoordinator.tryRegister(studyUID)) {
                    SynchronizedFileQueue.getInstance().addFileTaskModel(taskModel, false);

                    if (!SynchronizedFileQueue.getInstance().anyTaskWithNullUID()) {
                        log.debug("No unprocessed UIDs, throttling FileTaskProcessor...");
                        ThreadUtil.pause(30000);
                    }
                    continue;
                }
            }
            
            // Confirm that the file is completely written.
            // If not then send it for reprocessing.
            if (FileUtil.isCompletelyWritten(path.toString())) {
                processFile(path);
            } else {
                requeue(path);
            }
        }
        log.info("STOPPED");
    }

    /**
     * Re-queue the file in the FileQUeue
     *
     * @param path the path of the file to re-queue
     */
    private void requeue(Path path) {
        ThreadUtil.pause(500);
        SynchronizedFileQueue.getInstance().addFileTaskModel(path.toString());
    }

    /**
     * Processes the DICOM file located at the specified path. Parses the DICOM
     * file, checks the modality, copies the file to a destination path, and
     * saves the DICOM file.
     *
     * @param path The path to the DICOM file to be processed.
     * @throws IOException If an error occurs during file operations or if the
     * File is not a DICOM.
     */
    private void processFile(Path path) {
        DicomFile dicom = new DicomFile(path);
        if (!dicom.isValid()) {
            return;
        }
        if (hasDicom(dicom)) {
            log.warn(path.toString() + " ignored: is duplicate.");
            return;
        }
        boolean performScanDateCheck = Configuration.getConfigurationInstance().getBoolean(ConfigurationProperty.performScanDateCheck);
        if (performScanDateCheck
                && isAcquiredBeforeScanStartDate(dicom)) {
            log.warn(path.toString() + " ignored: acquired before scan start date.");
            return;
        }
        if (dicom.isOfExcludedModality()) {
            log.warn(path.toString() + " ignored: is of excluded modality.");
            return;
        }

        var studyUID = dicom.getStudyInstanceUID();
        if (!SerialProcessingCoordinator.tryRegister(studyUID)) {
            String filePath = path.toString();
            FileTaskQueueModel newTaskModel = new FileTaskQueueModel(filePath);
            newTaskModel.setStudInstanceUID(studyUID);
            SynchronizedFileQueue.getInstance().addFileTaskModel(newTaskModel, false);
            return;
        }

        Path destPath = FileUtil.buildDestinationPath(path, dicom.getStudyInstanceUID());
        var destinationFile = FileUtil.copyFile(path, destPath);
        if (destinationFile == null) {
            log.warn("Unable to copy file " + path.toString());
            return;
        }
        dicom.setPath(destPath);
        saveDicom(dicom);
        DateTimeUtil.updateSavePoint();
    }

    /**
     * Checks if the acquisition date and time of the given DicomFile is before
     * the configured scan start date.
     *
     * @param dicom The DicomFile to check.
     * @return true if the DicomFile was acquired before the scan start date;
     * false otherwise.
     */
    private boolean isAcquiredBeforeScanStartDate(DicomFile dicom) {
        // Retrieve the scan start date configuration in milliseconds.
        long scanStartDateMillis = DateTimeUtil.getScanStartDate();
        // Convert the milliseconds to a Date object.
        Date scanStartDate = Date.from(Instant.ofEpochMilli(scanStartDateMillis));
        // Check if the DicomFile's acquisition date and time is before the scan start date.
        return dicom.getStudyDate().before(scanStartDate);
    }

    /**
     * Determines if a DicomFile with the given study instance UID and file path
     * exists in persistence.
     *
     * @param dicom The DicomFile to check.
     * @return true if a DicomFile with the specified study instance UID and
     * file path exists in persistence; false otherwise.
     */
    private boolean hasDicom(DicomFile dicom) {
        String studyInstanceUID = dicom.getStudyInstanceUID();
        String filePath = dicom.getPath().toString();
        return DicomFilePersistence.has(studyInstanceUID, filePath);
    }

    /**
     * Stops the file reader by terminating the run() method's loop.
     */
    public void stop() {
        fileReaderIsRunning = false;
    }

    /**
     * Saves the specified DICOM file to the database
     *
     * @param dicom The DICOM file to save.
     */
    private void saveDicom(DicomFile dicom) {
        String studyInstanceUID = dicom.getStudyInstanceUID();
        // if no studyInstanceUID then it must be an invalid DICOM
        if (studyInstanceUID != null) {
            if (DicomStudyPersistence.has(studyInstanceUID)) {
                processExistingStudy(dicom);
            } else {
                if (processNewStudy(dicom)) {
                    addToAggregator(dicom);
                }
            }
        }
        log.debug(dicom.getPath().getFileName().toString() + " saved as " + studyInstanceUID);
    }

    /**
     * Processes a new DICOM study by storing it in the database.
     *
     * @param dicom The DICOM file of the new study.
     * @return <code>True</code> if the study is successfully stored,
     * <code>False</code> otherwise.
     */
    private boolean processNewStudy(DicomFile dicom) {
        boolean isComplete = false;
        try {
            if (dicom.store() > 0) {
                DicomStudy study = storeStudy(dicom);
                if (study != null) {
                    isComplete = true;
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        }
        return isComplete;
    }

    /**
     * Processes an existing <b>DICOM</b> study by updating the database.
     *
     * @param dicom The <b>DICOM</b> file of the existing study.
     */
    private void processExistingStudy(DicomFile dicom) {
        String studyInstanceUID = dicom.getStudyInstanceUID();
        String path = dicom.getPath().toString();
        boolean hasDicom = DicomFilePersistence.has(studyInstanceUID, path);
        if (!hasDicom) {
            try {
                int storeResult = dicom.store();
                if (storeResult > 0) {
                    DicomStudy study = DicomStudyPersistence.get(studyInstanceUID);
                    study.setStatus(SCANNING);
                    study.update();
                    long newEvent = System.currentTimeMillis();
                    SynchronizedDicomStudyAggregratorQueue.updateDicomStudyAggregatorTask(studyInstanceUID, newEvent);
                }
            } catch (SQLException ex) {
                log.error(ex.getMessage(), ex);
            }
        }
    }

    /**
     * Adds a task to the <b>DICOM</b> Study Aggregator queue.
     *
     * @param dicom The <b>DICOM</b> file to add to the queue.
     */
    private void addToAggregator(DicomFile dicom) {
        DicomStudyAggregratorTaskModel taskModel;
        String studyInstanceUID = dicom.getStudyInstanceUID();
        long lastAppendTimeStamp = System.currentTimeMillis();
        taskModel = new DicomStudyAggregratorTaskModel(lastAppendTimeStamp, studyInstanceUID, 1);
        SynchronizedDicomStudyAggregratorQueue.addDicomStudyAggregratorTask(taskModel);
        tableModel.addRow(dicom.getPatientName(), dicom.getStudyInstanceUID(), SCANNING);
    }

    /**
     *
     * @param dicom the <b>DICOM</b> file to create the <b>Study</b> from.
     * @return the <b>DICOM</b> Study or <b>NULL</b>
     */
    private DicomStudy storeStudy(DicomFile dicom) {
        DicomStudy study = new DicomStudy(
                dicom.getStudyInstanceUID(),
                dicom.getStudyDate(),
                dicom.getStudyDateTime(),
                dicom.getAcquisitionDateTime(),
                dicom.getContentDateTime(),
                dicom.getSeriesDateTime(),
                dicom.getManufacturer(),
                dicom.getManufacturerModelName(),
                dicom.getManufacturerModelVersion(),
                dicom.getPatientId(),
                dicom.getPatientName(),
                dicom.getPatientBirthDate(),
                dicom.getPatientSex(),
                dicom.getInstitutionName(),
                dicom.getInstitutionAddress(),
                dicom.getReferringPhysicianName(),
                ProcessStatus.SCANNING,
                new DicomStudyMeta()
        );
        if (study.store() > 0) {
            log.debug("Study[" + study.getStudyInstanceUID() + "] CREATED");
            return study;
        } else {
            return null;
        }
    }
}
