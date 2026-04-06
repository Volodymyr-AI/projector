package com.radicall.radsync.dicom.impl;

import com.radicall.radsync.dicom.DicomStudyMeta;
import com.radicall.radsync.enums.ProcessStatus;
import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

/**
 *
 * @author Mark
 */
public interface DicomStudyInterface {

    public int getId();
    public void setId(int id);

    public String getStudyInstanceUID();
    public void setStudyInstanceUID(String studyInstanceUID);

    public Date getStudyDate();
    public void setStudyDate(Date studyDate);
    
    public Date getStudyDateTime();
    public void setStudyDateTime(Date studyDateTime);
    
    public Date getAcquisitionDateTime();
    public void setAcquisitionDateTime(Date acquisitionDateTime);
    
    public Date getContentDateTime();
    public void setContentDateTime(Date contentDateTime);
    
    public Date getSeriesDateTime();
    public void setSeriesDateTime(Date seriesDateTime);

    public int getDicomCount();
    public void setDicomCount(int dicomCount);

    public String getManufacturer();
    public void setManufacturer(String manufacturer);

    public String getManufacturerModelName();
    public void setManufacturerModelName(String manufacturerModelName);

    public String getManufacturerModelVersion();
    public void setManufacturerModelVersion(String manufacturerModelVersion);

    public String getPatientId();
    public void setPatientId(String patientId);

    public String getPatientName();
    public void setPatientName(String patientName);

    public Date getPatientBirthDate();
    public void setPatientBirthDate(Date patientBirthDate);

    public String getPatientSex();
    public void setPatientSex(String patientSex);

    public String getInstitutionName();
    public void setInstitutionName(String institutionName);

    public String getInstitutionAddress();
    public void setInstitutionAddress(String institutionAddress);

    public String getReferringPhysicianName();
    public void setReferringPhysicianName(String referringPhysicianName);

    public int getWorklistId();
    public void setWorklistId(int worklistId);

    public DicomStudyMeta getMeta();
    public void setMeta(DicomStudyMeta meta);

    public ProcessStatus getStatus();
    public void setStatus(ProcessStatus status);

    public List<String> getDicoms();
    public void setDicoms(List<String> dicoms);

    public List<String> getPaths();
    public void setPaths(List<String> paths);

    public String getZipPath();
    public void setZipPath(String zipPath);

    public String getS3Object();
    public void setS3Object(String s3Object);
    
    public String getLink();
    public void setLink(String link);
}
