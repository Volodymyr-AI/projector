package com.radicall.radsync.dicom.impl;

import java.nio.file.Path;
import java.util.Date;

/**
 *
 * @author Mark
 */
public interface DicomFileInterface {
    
   
    
    public boolean isValid();
    
    public int getId();
    public void setId(int id);
    
    public Path getPath();
    public void setPath(Path path);
    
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
    
    public int getInstanceNumber();
    public void setInstanceNumber(int instanceNumber);
    
    public String getManufacturer();
    public void setManufacturer(String manufacturer);
    
    public String getManufacturerModelName();
    public void setManufacturerModelName(String manufacturerModelName);
    
    public String getManufacturerModelVersion();
    public void setManufacturerModelVersion(String manufactuerModelVersion);
    
    public String getPatientId();
    public void setPatientId(String patientId);
    
    public String getPatientName();
    public void setPatientName(String patientName);
    
    public Date getPatientBirthDate();
    public void setPatientBirthDate(Date patientBirthDate);
    
    public String getPatientSex();
    public void setPatientSex(String patientSex);
    
    public String getModality();
    public void setModality(String modality);
    
    public String getInstitutionName();
    public void setInstitutionName(String institutionName);
    
    public String getInstitutionAddress();
    public void setInstitutionAddress(String institutionAddress);
    
    public String getReferringPhysicianName();
    public void setReferringPhysicianName(String referringPhysicianName);
    
    public Boolean getStatus();
    public void setStatus(Boolean status);
    
    public String getSopInstanceUID();
    public void setSopInstanceUID(String sopInstanceUID);
}
