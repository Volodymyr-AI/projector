package com.radicall.radsync.database;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.dicom.DicomFile;
import com.radicall.radsync.dicom.DicomStudy;
import com.radicall.radsync.dicom.DicomStudyMeta;
import com.radicall.radsync.enums.ProcessStatus;
import static com.radicall.radsync.enums.ProcessStatus.SCANNING;
import com.radicall.radsync.model.DicomLiteModel;
import com.radicall.radsync.util.DateTimeUtil;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 *
 * @author Warren - Work
 */
@Deprecated
public class DicomDatabase {

    private Log log = new Log(DicomDatabase.class);
    private ObjectMapper objectMapper;

    public DicomDatabase() {
        objectMapper = new ObjectMapper();
    }

    public ArrayList<DicomLiteModel> generateDicomUiModelsFromDatabase() {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<DicomLiteModel> resultList = new ArrayList<DicomLiteModel>();
        String sql = "SELECT * FROM Studies";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.closeOnCompletion();
            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    String studyInstanceUID = result.getString("studyInstanceUID");
                    ProcessStatus processStatus = ProcessStatus.valueOf(result.getString("status"));
                    String patientName = result.getString("patientName");
                    DicomLiteModel model = new DicomLiteModel(studyInstanceUID, processStatus, patientName);
                    resultList.add(model);
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    /*Insert Row/s CodeBlock*/
    public final int insertDicomFile(
            String studyInstanceUID,
            Date studyDate,
            Date studyDateTime,
            Date acquisitionDateTime,
            Date contentDateTime,
            Date seriesDateTime,
            Date patientBirthDate,
            int instanceNumber,
            Path path,
            String modality,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            String sopInstanceUID,
            Boolean status) {
        int resultId = 0;

        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        String sql = "INSERT INTO dicom ("
                + "path,"
                + "studyInstanceUID,"
                + "studyDate,"
                + "studyDateTime,"
                + "acquisitionDateTime,"
                + "contentDateTime,"
                + "seriesDateTime,"
                + "instanceNumber,"
                + "manufacturer,"
                + "manufacturerModelName,"
                + "manufacturerModelVersion,"
                + "patientId,"
                + "patientName,"
                + "patientBirthDate,"
                + "patientSex,"
                + "modality,"
                + "institutionName,"
                + "institutionAddress,"
                + "referringPhysicianName,"
                + "sopInstanceUID,"
                + "status"
                + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, path.toString());
            preparedStatement.setString(2, studyInstanceUID);
            preparedStatement.setDate(3, convertDate(studyDate));
            preparedStatement.setDate(4, convertDate(studyDateTime));
            preparedStatement.setDate(5, convertDate(acquisitionDateTime));
            preparedStatement.setDate(6, convertDate(contentDateTime));
            preparedStatement.setDate(7, convertDate(seriesDateTime));
            preparedStatement.setInt(8, instanceNumber);
            preparedStatement.setString(9, manufacturer);
            preparedStatement.setString(10, manufacturerModelName);
            preparedStatement.setString(11, manufacturerModelVersion);
            preparedStatement.setString(12, patientId);
            preparedStatement.setString(13, patientName);
            preparedStatement.setDate(14, convertDate(patientBirthDate));
            preparedStatement.setString(15, patientSex);
            preparedStatement.setString(16, modality);
            preparedStatement.setString(17, institutionName);
            preparedStatement.setString(18, institutionAddress);
            preparedStatement.setString(19, referringPhysicianName);
            preparedStatement.setString(20, sopInstanceUID);
            preparedStatement.setBoolean(21, status);
            preparedStatement.execute();
            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (resultSet.next()) {
                    resultId = resultSet.getInt(1);
                } else {
                    throw new SQLException("Creating failed, no ID obtained.");
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultId;
        }
    }

    public int insertDicomStudy(
            String studyInstanceUID,
            Date studyDate,
            Date patientBirthDate,
            ArrayList<Path> paths,
            ProcessStatus status,
            DicomStudyMeta meta,
            Path zipPath,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        int resultId = 0;
        String pathsStr;
        String statusStr;
        String metaStr;
        String zipPathStr;
        String sql = "INSERT INTO studies ("
                + "studyInstanceUID,"
                + "studyDate,"
                + "dicomCount,"
                + "manufacturer,"
                + "manufacturerModelName,"
                + "manufacturerModelVersion,"
                + "patientId,"
                + "patientName,"
                + "patientBirthDate,"
                + "patientSex,"
                + "institutionName,"
                + "institutionAddress,"
                + "referringPhysicianName,"
                + "paths,"
                + "status,"
                + "meta,"
                + "zip"
                + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try {
            pathsStr = (paths != null)
                    ? objectMapper.writeValueAsString(paths)
                    : "";
        } catch (JsonProcessingException ex) {
            pathsStr = "";
        }
        statusStr = (status != null) ? status.toString() : "";
        metaStr = (meta != null) ? metaToJson(meta) : "";
        zipPathStr = (zipPath != null) ? zipPath.toString() : null;
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.setDate(2, convertDate(studyDate));
            preparedStatement.setInt(3, paths != null ? paths.size() : 0);
            preparedStatement.setString(4, manufacturer);
            preparedStatement.setString(5, manufacturerModelName);
            preparedStatement.setString(6, manufacturerModelVersion);
            preparedStatement.setString(7, patientId);
            preparedStatement.setString(8, patientName);
            preparedStatement.setDate(9, convertDate(patientBirthDate));
            preparedStatement.setString(10, patientSex);
            preparedStatement.setString(11, institutionName);
            preparedStatement.setString(12, institutionAddress);
            preparedStatement.setString(13, referringPhysicianName);
            preparedStatement.setString(14, pathsStr);
            preparedStatement.setString(15, statusStr);
            preparedStatement.setString(16, metaStr);
            preparedStatement.setString(17, zipPathStr);
            preparedStatement.execute();
            try (ResultSet resultSet = preparedStatement.getGeneratedKeys()) {
                if (resultSet.next()) {
                    resultId = resultSet.getInt(1);
                } else {
                    throw new SQLException("Creating failed, no ID obtained.");
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultId;
        }
    }

    /**
     *
     * @param studyInstanceUID
     * @return
     * @deprecated
     */
    @Deprecated
    public ArrayList<String> getDicomFileListByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<String> resultList = new ArrayList<String>();
        String sql = "SELECT * FROM Dicom WHERE studyInstanceUID = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.closeOnCompletion();

            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    resultList.add(getDicomFromResult(result).getPath().toString());
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    public ArrayList<String> getUnhostedDicomFileListByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<String> resultList = new ArrayList<String>();
        String sql = "SELECT * FROM Dicom WHERE studyInstanceUID = ? AND status <> 200";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.closeOnCompletion();

            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    resultList.add(getDicomFromResult(result).getPath().toString());
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    /*Get Object Row/s CodeBlock*/
    public DicomFile getFirstDicomFileByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        DicomFile resultFile = null;
        String sql = "SELECT * FROM Dicom WHERE studyInstanceUID = ? LIMIT 1";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.closeOnCompletion();
            try (ResultSet result = preparedStatement.executeQuery()) {
                result.next();
                resultFile = getDicomFromResult(result);
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultFile;
        }
    }

    /*Get Object Row/s CodeBlock*/
    public ArrayList<String> getDicomSOPInstanceUIDListByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<String> resultList = new ArrayList<String>();
        String sql = "SELECT * FROM Dicom WHERE studyInstanceUID = ? AND sopInstanceUID IS NOT NULL";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.closeOnCompletion();

            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    resultList.add(getDicomFromResult(result).getSopInstanceUID());
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    public ArrayList<String> getFullDicomFileList() {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<String> resultList = new ArrayList<String>();
        String sql = "SELECT path FROM Dicom";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    resultList.add(result.getString("path"));
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    public ArrayList<String> getFullSOPInstanceUIDList() {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        ArrayList<String> resultList = new ArrayList<String>();
        String sql = "SELECT sopInstanceUID FROM Dicom";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    resultList.add(result.getString("path"));
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return resultList;
        }
    }

    public String getZipByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        String columnStringValue = null;
        String sql = "SELECT zip FROM studies WHERE studyInstanceUID = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            try (ResultSet result = preparedStatement.executeQuery()) {
                //result != null && !result.isClosed() && result.next()
                if (result.next()) {

                    columnStringValue = result.getString("zip");
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
        }
        return columnStringValue;
    }

    public DicomStudy getDicomStudy(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        DicomStudy dicomStudy = null;
        String sql = "SELECT * FROM studies WHERE studyInstanceUID = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            try (ResultSet result = preparedStatement.executeQuery()) {
                if (result.next()) {
                    dicomStudy = getDicomStudyFromResult(result);
                }
            }
        } catch (SQLException | JsonProcessingException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return dicomStudy;
        }
    }

    public int getWorkListIDByStudyInstanceUID(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        int columnStringValue = 0;
        String sql = "SELECT worklistId FROM studies WHERE studyInstanceUID = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            try (ResultSet result = preparedStatement.executeQuery()) {
                if (result.next()) {

                    columnStringValue = result.getInt("worklistId");
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
        }
        return columnStringValue;
    }

    public List<String> getPathsByStudyInstanceUID(String studyInstanceUID) {
        List<String> paths = new ArrayList<String>();

        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        String sql = "SELECT path FROM Dicom WHERE studyInstanceUID = ?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            try (ResultSet result = preparedStatement.executeQuery()) {
                while (result.next()) {
                    String path = result.getString("path");
                    paths.add(path);
                }
            }
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {

            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return paths;
        }
    }

    public Boolean updateDicomHostingStatus(String studyInstanceUID, String path, int status) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        Boolean response = false;
        String sql = "UPDATE dicom SET "
                + "status=?"
                + " WHERE studyInstanceUID=? AND path=?";

        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setInt(1, status);
            preparedStatement.setString(2, studyInstanceUID);
            preparedStatement.setString(3, path);
            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        }
    }

    /*Update Row/Table CodeBlock*/
    public Boolean updateStudyProcessStatus(String studyInstanceUID, ProcessStatus processStatus) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        Boolean response = false;
        String sql = "UPDATE `studies` SET "
                + "status=?"
                + " WHERE studyInstanceUID=?";

        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, processStatus.toString());
            preparedStatement.setString(2, studyInstanceUID);
            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        }
    }

    public Boolean incrementStudyDicomFileCount(String studyInstanceUID) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        Boolean response = false;
        String sql = "UPDATE studies SET "
                + "dicomCount = dicomCount +1"
                + " WHERE studyInstanceUID=?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        }
    }

    public Boolean updateStudyProcessStatusWithZipFilePath(String studyInstanceUID, String zipPath, ProcessStatus processStatus) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        Boolean response = false;
        String sql = "UPDATE studies SET "
                + "zip=?,"
                + "status=?"
                + " WHERE studyInstanceUID=?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, zipPath);
            preparedStatement.setString(2, processStatus.toString());
            preparedStatement.setString(3, studyInstanceUID);

            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        }
    }

    public Boolean updateWorkListIdWithStudyInstanceUID(String studyInstanceUID, String worklistId) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        Boolean response = false;
        String sql = "UPDATE studies SET "
                    +"worklistId=? "
                    +"WHERE studyInstanceUID=?";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, worklistId);
            preparedStatement.setString(2, studyInstanceUID);

            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        } 
    }

    public Boolean updateDicomStudy(
            Date studyDate,
            Date patientBirthDate,
            ArrayList<Path> paths,
            ProcessStatus status,
            String patientName,
            DicomStudyMeta meta,
            Path zipPath,
            String studyInstanceUID,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            int id) {
        Connection connection = HSQLDBConnectionPool.getInstance().getConnection();
        String pathsStr;
        String statusStr;
        String metaStr;
        String zipPathStr;
        Boolean response = false;
        String sql = "UPDATE studies SET "
                + "studyInstanceUID=?,"
                + "studyDate=?,"
                + "dicomCount=?,"
                + "manufacturer=?,"
                + "manufacturerModelName=?,"
                + "manufacturerModelVersion=?,"
                + "patientId=?,"
                + "patientName=?,"
                + "patientBirthDate=?,"
                + "patientSex=?,"
                + "institutionName=?,"
                + "institutionAddress=?,"
                + "referringPhysicianName=?,"
                + "paths=?,"
                + "status=?,"
                + "meta=?,"
                + "zip=?"
                + " WHERE `id`=?";
        try {
            pathsStr = (paths != null)
                    ? objectMapper.writeValueAsString(paths)
                    : "";
        } catch (JsonProcessingException ex) {
            pathsStr = "";
        }
        statusStr = (status != null) ? status.toString() : "";
        metaStr = (meta != null) ? metaToJson(meta) : "";
        zipPathStr = (zipPath != null) ? zipPath.toString() : "";
        try (PreparedStatement preparedStatement = connection.prepareStatement(sql)) {
            preparedStatement.setString(1, studyInstanceUID);
            preparedStatement.setDate(2, convertDate(studyDate));
            preparedStatement.setInt(3, paths.size());
            preparedStatement.setString(4, manufacturer);
            preparedStatement.setString(5, manufacturerModelName);
            preparedStatement.setString(6, manufacturerModelVersion);
            preparedStatement.setString(7, patientId);
            preparedStatement.setString(8, patientName);
            preparedStatement.setDate(9, convertDate(patientBirthDate));
            preparedStatement.setString(10, patientSex);
            preparedStatement.setString(11, institutionName);
            preparedStatement.setString(12, institutionAddress);
            preparedStatement.setString(13, referringPhysicianName);
            preparedStatement.setString(14, pathsStr);
            preparedStatement.setString(15, statusStr);
            preparedStatement.setString(16, metaStr);
            preparedStatement.setString(17, zipPathStr);
            preparedStatement.setInt(18, id);
            response = (preparedStatement.executeUpdate() > 0);
        } catch (SQLException ex) {
            log.error(ex.getMessage(), ex);
        } finally {
            HSQLDBConnectionPool.getInstance().releaseConnection(connection);
            return response;
        }
    }

    /*Result Set Interpeter Code Block */
    private DicomStudy getDicomStudyFromResult(ResultSet result) throws SQLException, JsonProcessingException {
        int id = result.getInt("id");
        String studyInstanceUID = result.getString("studyInstanceUID");
        Date studyDate = result.getDate("studyDate");
        Date studyDateTime = result.getDate("studyDateTime");
        Date acquisitionDateTime = result.getDate("acquisitionDateTime");
        Date contentDateTime = result.getDate("contentDateTime");
        Date seriesDateTime = result.getDate("seriesDateTime");
        int dicomCount = result.getInt("dicomCount");
        String manufacturer = result.getString("manufacturer");
        String manufacturerModelName = result.getString(
                "manufacturerModelName"
        );
        String manufacturerModelVersion = result.getString(
                "manufacturerModelVersion"
        );
        String patientId = result.getString("patientId");
        String patientName = result.getString("patientName");
        Date patientBirthDate = result.getDate("patientBirthDate");
        String patientSex = result.getString("patientSex");
        String institutionName = result.getString("institutionName");
        String institutionAddress = result.getString("institutionAddress");
        String referringPhysicianName = result.getString("referringPhysicianName");
        int worklistId = result.getInt("worklistId");
        List<String> paths = objectMapper.readValue(
                result.getString("paths"),
                new TypeReference<List<String>>() {
        }
        );
        ProcessStatus status = ProcessStatus.valueOf(
                result.getString("status")
        );
        DicomStudyMeta meta = jsonToMeta(
                result.getString("meta")
        );
        String zipPath = result.getString("zip");
        String s3Object = result.getString("s3Object");
        String link = result.getString("link");
        List<String> dicoms = new ArrayList<String>();
        if (status == SCANNING) {
            dicoms = getPathsByStudyInstanceUID(
                    studyInstanceUID
            );
        }
        DicomStudy dicomStudy = new DicomStudy(
                id,
                studyInstanceUID,
                studyDate,
                studyDateTime,
                acquisitionDateTime,
                contentDateTime,
                seriesDateTime,
                manufacturer,
                manufacturerModelName,
                manufacturerModelVersion,
                patientId,
                patientName,
                patientBirthDate,
                patientSex,
                institutionName,
                institutionAddress,
                referringPhysicianName,
                worklistId,
                dicoms,
                paths,
                status,
                meta,
                zipPath,
                s3Object,
                link
        );
        if (status != SCANNING) {
            dicomStudy.setDicomCount(dicomCount);
        }
        return dicomStudy;
    }

    private DicomFile getDicomFromResult(ResultSet result) throws SQLException {
        int id = result.getInt("id");
        Path path = Path.of(result.getString("path"));
        String studyInstanceUID = result.getString("studyInstanceUID");
        Date studyDate = result.getDate("studyDate");
        Date studyDateTime = result.getDate("studyDateTime");
        Date acquisitionDateTime = result.getDate("acquisitionDateTime");
        Date contentDateTime = result.getDate("contentDateTime");
        Date seriesDateTime = result.getDate("seriesDateTime");
        int instanceNumber = result.getInt("instanceNumber");
        String manufacturer = result.getString("manufacturer");
        String manufacturerModelName = result.getString("manufacturerModelName");
        String manufacturerModelVersion = result.getString("manufacturerModelVersion");
        String patientId = result.getString("patientId");
        String patientName = result.getString("patientName");
        Date patientBirthDate = result.getDate("patientBirthDate");
        String patientSex = result.getString("patientSex");
        String modality = result.getString("modality");
        String institutionName = result.getString("institutionName");
        String institutionAddress = result.getString("institutionAddress");
        String referringPhysicianName = result.getString("referringPhysicianName");
        String sopInstanceUID = result.getString("sopInstanceUID");
        boolean status = result.getBoolean("status");
        DicomFile dicomFile = new DicomFile(
                id,
                path,
                studyInstanceUID,
                sopInstanceUID,
                studyDate,
                studyDateTime,
                acquisitionDateTime,
                contentDateTime,
                seriesDateTime,
                instanceNumber,
                manufacturer,
                manufacturerModelName,
                manufacturerModelVersion,
                patientId,
                patientName,
                patientBirthDate,
                patientSex,
                modality,
                institutionName,
                institutionAddress,
                referringPhysicianName,
                status
        );
        return dicomFile;
    }

    private String metaToJson(DicomStudyMeta dicomStudyMeta) {
        try {
            return objectMapper.writeValueAsString(dicomStudyMeta);
        } catch (JsonProcessingException ex) {
            log.error(ex.getMessage(), ex);
        }
        return null;
    }

    private DicomStudyMeta jsonToMeta(String json) {
        try {
            return objectMapper.readValue(json, DicomStudyMeta.class);
        } catch (JsonProcessingException ex) {
            log.error(ex.getMessage(), ex);
        }
        return null;
    }
    
    private static java.sql.Date convertDate(java.util.Date date) {
        return DateTimeUtil.convertDate(date);
    }
}
