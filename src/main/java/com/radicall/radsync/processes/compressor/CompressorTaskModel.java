package com.radicall.radsync.processes.compressor;

import com.radicall.radsync.database.DicomDatabase;
import com.radicall.radsync.dicom.DicomFile;
import com.radicall.radsync.filesystem.DirectoryParser;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.model.DashboardTableModel;
import com.radicall.radsync.util.DateTimeUtil;
import com.radicall.radsync.util.FileUtil;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * This class serves as the TaskModel for the CompressorTaskProcessor class. It
 * holds data regarding the studyInstanceUid and its associate files to be
 * compressed.
 *
 * @author Warren - Work
 */
public class CompressorTaskModel {
    private final Log log = new Log(CompressorTaskModel.class);
    private final String studyInstanceUid;
    private ArrayList<String> dicomFilePathList;
    private final DicomDatabase dicomDBConnection = new DicomDatabase();
    private int taskRetryCount = 1;
    private final int MAX_RETRY_COUNT = 3;
    private final int RETRY_DELAY_MINUTES = 10;
    private boolean finalized = false;
    
    public CompressorTaskModel(String studInstanceUid) {
        this.studyInstanceUid = studInstanceUid;
        retrieveDicomFileList(studInstanceUid);
    }

    public CompressorTaskModel(String studInstanceUid, ArrayList<String> dicomFilePathList) {
        this.studyInstanceUid = studInstanceUid;
        this.dicomFilePathList = dicomFilePathList;
    }

    public String getStudyInstanceUid() {
        return studyInstanceUid;
    }

    public ArrayList<String> getDicomFilePathList() {
        return dicomFilePathList;
    }

    protected void finalCheck() {
        if (finalized)
            return;
        ArrayList<String> forCompressionSOPUIDList = dicomDBConnection.getDicomSOPInstanceUIDListByStudyInstanceUID(studyInstanceUid);
        try {
            // Retrieve matching files from the watch directory
            ArrayList<String> unverifiedFileList = listFiles(forCompressionSOPUIDList);
            for (String unverifiedFile : unverifiedFileList) {
                this.dicomFilePathList.add(unverifiedFile);
                Path path = Paths.get(unverifiedFile);
                Path destPath = FileUtil.buildDestinationPath(path, studyInstanceUid);
                // Attempt to copy file to the dicom_assets. Skip file if copy failed.
                File destinationFile = FileUtil.copyFile(path, destPath);
                if (destinationFile == null)
                    continue;
                DicomFile dicomFile = new DicomFile(destPath);
                log.debug("Identified Unverified DCM File: SOPInstanceUID: " + dicomFile.getSopInstanceUID() + " , filePath:" + unverifiedFile);
                try {
                    dicomFile.store();
                    dicomDBConnection.incrementStudyDicomFileCount(studyInstanceUid);
                    DashboardTableModel.getInstance().addDicomFilePath(studyInstanceUid, unverifiedFile, dicomFile.getSopInstanceUID());
                } catch (SQLException ex) {
                    log.error(ex.getMessage(), ex);
                }
            }
        } catch (IOException ex) {
            log.error(ex.getMessage(), ex);
        }
        finalized = true;
    }

    /**
     * Performs a {@link DirectoryParser#directoryScan directory scan} of the
     * watch directory using FileCondition created by {@link #getFileWalkerCondition}
     * and FileAction created by {@link #getFileWalkerAction}.
     * 
     * @param forCompressionSOPInstanceUID An ArrayList containing
     * SOPInstanceUIDs that are considered for compression.
     *
     * @return An ArrayList containing the absolute paths of files that meet all
     * the conditions.
     *
     * @throws IOException If an I/O error occurs during file traversal.
     */
    private ArrayList<String> listFiles(ArrayList<String> forCompressionSOPInstanceUID) throws IOException {
        // Initialize a HashMap to store the paths and studyUIDs of the files that meet all the conditions
        final ArrayList<String> files = new ArrayList<>();
        DirectoryParser directoryParser = new DirectoryParser(
            getWatchDirectory(),
            getFileWalkerCondition(forCompressionSOPInstanceUID),
            getFileWalkerAction(files),
            () -> {}
        );
        directoryParser.scan();
        return files;
    }
    
    /**
     * Creates and returns a FileCondition that performs a series of checks on
     * the given file and returns True if all of the following checks have been passed:
     * <ul><li>File is created after Scan Start Date and Save Point</li>
     * <li>File has a valid extension</li>
     * <li>File is completely written</li>
     * <li>Dicom of the file is valid</li>
     * <li>Study Instance UID of the file equals to that of this CompressorTaskModel</li>
     * <li>SOPInstanceUID of the file is not contained in the given Collection</li>
     * <li>Study Date timestamp of the file is higher than Scan Start Date and Save Point</li></ul>
     * 
     * @param forCompressionSOPInstanceUID A Collection of Strings that represent SOPInstanceUIDs of the files this check should ignore.
     * @return A BiFunction representing a FileCondition
     */
    private BiFunction<BasicFileAttributes, Path, Boolean> getFileWalkerCondition(Collection<String> forCompressionSOPInstanceUID) {
        // Get the scan start date and the save point as long values (in milliseconds).
        long scanStartDate = getScanStartDate();
        long scanSavePoint = getSavePoint();
        return (attrs, path) -> {
            // Perform check on scan start date and save point date
            if (isFileCreatedBeforeStartAndSavePointDate(scanStartDate, scanSavePoint, attrs))
                return false;
            // Perform file extension check
            if (!FileUtil.isValidExtension(path))
                return false;
            if (!FileUtil.isValidPath(path))
                return false;
            // Perform file writability check
            if (!FileUtil.isCompletelyWritten(path.toString()))
                return false;
			
            // Create a DicomFile object to represent the file's DICOM properties.
            DicomFile dicom = new DicomFile(path);
            // Perform checks based on DICOM file properties:
            // Check if the DICOM file is valid according to its internal criteria.
            if (!dicom.isValid())
                return false;
            // Check if the StudyInstanceUID in the DICOM file matches the expected StudyInstanceUID.
            if (!dicom.getStudyInstanceUID().equals(studyInstanceUid))
                return false;
            // Check if the DICOM file's SOPInstanceUID is already in the list intended for compression.
            // If so, skip this file.
            if (forCompressionSOPInstanceUID.contains(dicom.getSopInstanceUID()))
                return false;
            // Check if the DICOM file has an allowed modality
            if (dicom.isOfExcludedModality())
                return false;
            // Check if the DICOM file's StudyDate is earlier than the scan start date.
            // If so, skip this file.
            if (dicom.getStudyDate().before(new Date(scanStartDate))) {
                return false;
            }
            
            return true;
        };
    }
    
    /**
     * Creates a FileAction that accepts Path as parameter and adds its absolute
     * path to the given Collection.
     * 
     * @param files A Collection of Strings to add to
     * @return Consumer representing FileAction
     */
    private Consumer<Path> getFileWalkerAction(Collection<String> files) {
        return (path) -> {
            // If all DICOM-related checks pass, add the absolute path of the file to the list.
            files.add(path.toAbsolutePath().toString());
        };
    }
    
    private static Path getWatchDirectory() {
        return FileUtil.getWatchDirectory();
    }

    /**
     * Checks if a file was created before both the scan start date and save
     * point date.
     *
     * This function determines whether a file, represented by its
     * BasicFileAttributes, was created before two specific timestamps: the scan
     * start date and the scan save point. Both timestamps are represented as
     * long values in milliseconds since the Unix epoch.
     *
     * @param scanStartDate The scan start date, represented as milliseconds
     * since the Unix epoch. This is the timestamp from which the scanning
     * process began.
     *
     * @param scanSavePoint The scan save point, represented as milliseconds
     * since the Unix epoch. This is a specific timestamp up to which file data
     * is considered valid.
     *
     * @param attrs BasicFileAttributes of the file in question. Contains
     * metadata including the file's creation time.
     *
     * @return Returns true if the file's creation time is before both the
     * scanStartDate and the scanSavePoint. Otherwise, returns false.
     */
    private boolean isFileCreatedBeforeStartAndSavePointDate(
            long scanStartDate,
            long scanSavePoint,
            BasicFileAttributes attrs
    ) {
        // Check if the file was created before the scan started
        boolean fileCreatedBeforeScanStartDate = attrs.creationTime().toMillis() < scanStartDate;
        // Check if the file was created before the save point
        boolean fileCreatedBeforeSavePoint = attrs.creationTime().toMillis() < scanSavePoint;
        // Return true only if both conditions are met
        return (fileCreatedBeforeScanStartDate && fileCreatedBeforeSavePoint);
    }

    private boolean retrieveDicomFileList(String studInstanceUid) {
        try {
            dicomFilePathList = dicomDBConnection.getDicomFileListByStudyInstanceUID(studInstanceUid);
            return true;
        } catch (Exception e) {
            log.error(e.getMessage());
            return false;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof CompressorTaskModel)) {
            return false;
        }
        CompressorTaskModel other = (CompressorTaskModel) o;
        boolean studyInstanceUidEquals = (this.studyInstanceUid == null && other.studyInstanceUid == null)
                || (this.studyInstanceUid != null && this.studyInstanceUid.equals(other.studyInstanceUid));
        return this.dicomFilePathList.size() == other.dicomFilePathList.size() && studyInstanceUidEquals;
    }

    @Override
    public int hashCode() {
        int result = 17;
        result = 31 * result * studyInstanceUid.hashCode();
        result = 31 * result * dicomFilePathList.hashCode();
        return result;
    }

    public void incrementTaskRetryCount() {
        taskRetryCount++;
    }

    public int getTaskRetryCount() {
        return taskRetryCount;
    }
    
    public boolean isRetriable() {
        return taskRetryCount <= MAX_RETRY_COUNT;
    }
    
    public boolean tryRescheduleSelf() {
        if (this.isRetriable()) {
            Runnable rescheduledTask = () -> {
                SynchronizedDicomCompressorQueue.addCompressorTask(this);
            };
            Executors.newSingleThreadScheduledExecutor().schedule(
                    rescheduledTask,
                    RETRY_DELAY_MINUTES,
                    TimeUnit.MINUTES);
            return true;
        }
        else return false;
	}
    
    private static long getScanStartDate() {
        return DateTimeUtil.getScanStartDate();
    }
    
    private static long getSavePoint() {
        return DateTimeUtil.getSavePoint();
    }
}
