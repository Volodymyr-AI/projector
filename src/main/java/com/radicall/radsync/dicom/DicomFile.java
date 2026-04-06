/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.radicall.radsync.dicom;

import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.dicom.impl.DicomFileInterface;
import com.radicall.radsync.dicom.impl.DicomFilePersistence;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.util.DateTimeUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomStreamException;

/**
 *
 * @author Mark
 */
public class DicomFile implements DicomFileInterface, DicomFilePersistence {
    private static final Log log = new Log(DicomFile.class);

    private Attributes dicomDataset;
    private boolean validDicom = false;
    @Getter
    @Setter
    private int id;
    @Getter
    @Setter
    private Path path;
    @Getter
    @Setter
    private String studyInstanceUID;
    @Getter
    @Setter
    private Date studyDate;
    @Getter
    @Setter
    private Date studyDateTime;
    @Getter
    @Setter
    private Date acquisitionDateTime;
    @Getter
    @Setter
    private Date contentDateTime;
    @Getter
    @Setter
    private Date seriesDateTime;
    @Getter
    @Setter
    private int instanceNumber;
    @Getter
    @Setter
    private String manufacturer;
    @Getter
    @Setter
    private String manufacturerModelName;
    @Getter
    @Setter
    private String manufacturerModelVersion;
    @Getter
    @Setter
    private String patientId;
    @Getter
    @Setter
    private String patientName;
    @Getter
    @Setter
    private Date patientBirthDate;
    @Getter
    @Setter
    private String patientSex;
    @Getter
    @Setter
    private String modality;
    @Getter
    @Setter
    private String institutionName;
    @Getter
    @Setter
    private String institutionAddress;
    @Getter
    @Setter
    private String referringPhysicianName;
    @Getter
    @Setter
    private String sopInstanceUID;
    @Getter
    @Setter
    private Boolean status = false;

    /**
     *
     * @param path
     */
    public DicomFile(Path path) {
        this.path = path;
        try {
            validDicom = loadDicom(path);
            if (validDicom) {
                parseDicomDataset();
            }
        } catch (DicomStreamException ex) {
            validDicom = false;
            log.warn("Not a DICOM Stream: DicomStreamException at " + path.toString());
        } catch (EOFException ex) {
            validDicom = false;
            log.warn("Not a DICOM Stream: EndOfFileException at " + path.toString());
        } catch (NullPointerException ex) {
            validDicom = false;
            // Unwind the stack trace for more info
            String logMessage = "\n" + ex.getMessage();
            for (var trace : ex.fillInStackTrace().getStackTrace()) {
                logMessage += "\n\tat " + trace.toString();
            }
            log.warn("DICOM contains unhandled null values: " + path.toString() + logMessage);
        } catch (IOException ex) {
            validDicom = false;
            log.error(ex.getMessage(), ex);
        }
    }

    @Override
    public String toString() {
        String returnAble = "id:" + id + "\n"
            + "path:" + path.toString() + "\n"
            + "studyInstanceUID:" + studyInstanceUID + "\n"
            + "studyDate:" + studyDate + "\n"
            + "studyDateTime:" + studyDateTime + "\n"
            + "acquisitionDateTime:" + acquisitionDateTime + "\n"
            + "contentDateTime:" + contentDateTime + "\n"    
            + "seriesDateTime:" + seriesDateTime + "\n"    
            + "instanceNumber:" + instanceNumber + "\n"
            + "manufacturer:" + manufacturer + "\n"
            + "manufacturerModelName:" + manufacturerModelName + "\n"
            + "manufacturerModelVersion:" + manufacturerModelVersion + "\n"
            + "patientId:" + patientId + "\n"
            + "patientName:" + patientName + "\n"
            + "patientBirthDate:" + patientBirthDate + "\n"
            + "patientSex:" + patientSex + "\n"
            + "modality:" + institutionName + "\n"
            + "institutionAddress:" + referringPhysicianName + "\n"
            + "sopInstanceUID:" + sopInstanceUID + "\n";
        return returnAble;
    }

    /**
     *
     * @param id
     * @param path
     * @param studyInstanceUID
     * @param sopInstanceUID
     * @param studyDate
     * @param studyDateTime
     * @param acquisitionDateTime
     * @param contentDateTime
     * @param seriesDateTime
     * @param instanceNumber
     * @param manufacturer
     * @param manufacturerModelName
     * @param manufacturerModelVersion
     * @param patientId
     * @param patientName
     * @param patientBirthDate
     * @param patientSex
     * @param modality
     * @param institutionName
     * @param institutionAddress
     * @param referringPhysicianName
     * @param status
     */
    public DicomFile(
            int id,
            Path path,
            String studyInstanceUID,
            String sopInstanceUID,
            Date studyDate,
            Date studyDateTime,
            Date acquisitionDateTime,
            Date contentDateTime,
            Date seriesDateTime,
            int instanceNumber,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            Date patientBirthDate,
            String patientSex,
            String modality,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            boolean status
    ) {
        this.id = id;
        this.path = path;
        this.studyInstanceUID = studyInstanceUID;
        
        this.studyDate = studyDate;
        this.studyDateTime = studyDateTime;
        this.acquisitionDateTime = acquisitionDateTime;
        this.contentDateTime = studyDateTime;
        this.seriesDateTime = studyDateTime;
        
        this.instanceNumber = instanceNumber;
        this.manufacturer = manufacturer;
        this.manufacturerModelName = manufacturerModelName;
        this.manufacturerModelVersion = manufacturerModelVersion;

        this.patientId = patientId;
        this.patientName = patientName;
        this.patientBirthDate = patientBirthDate;
        this.patientSex = patientSex;

        this.modality = modality;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.referringPhysicianName = referringPhysicianName;
        this.sopInstanceUID = sopInstanceUID;
        this.status = status;
    }

    @Override
    public boolean isValid() {
        return this.validDicom;
    }

    public final boolean loadDicom() throws IOException {
        if (this.path != null) {
            return this.loadDicom(path);
        }
        return false;
    }

    public final boolean loadDicom(Path path) throws IOException {
        boolean response = false;
        try (DicomInputStream dicomInputStream = new DicomInputStream(path.toFile())) {
            dicomDataset = dicomInputStream.readDataset();
            response = (!dicomDataset.isEmpty());
            dicomInputStream.close();
        } catch (IOException ex) {
            throw ex;
        }
        return response;
    }

    private void parseDicomDataset() {
        if (dicomDataset.containsValue(Tag.StudyInstanceUID)) {
            studyInstanceUID = dicomDataset.getString(Tag.StudyInstanceUID);
        }
        
        studyDateTime = attemptDateTimeRead(Tag.StudyDate, Tag.StudyTime);
        contentDateTime = attemptDateTimeRead(Tag.ContentDate, Tag.ContentTime);
        seriesDateTime = attemptDateTimeRead(Tag.SeriesDate, Tag.SeriesTime);
        if (dicomDataset.containsValue(Tag.AcquisitionDateTime))
            acquisitionDateTime = dicomDataset.getDate(Tag.AcquisitionDateTime);
        else acquisitionDateTime = attemptDateTimeRead(Tag.AcquisitionDate, Tag.AcquisitionTime);
        
        /*  Study date priority:
            1. Content Date + Time
            2. Acquisition DateTime
            3. Acquisition Date + Time
            4. Series Date + Time
            5. Study Date + Time
        */
        studyDate = datePriorityChoice(contentDateTime,acquisitionDateTime,seriesDateTime,studyDateTime);
        
        /**
         * *************************************************
         * GET INSTANCE DETAILS
         */
        if (dicomDataset.containsValue(Tag.InstanceNumber)) {
            instanceNumber = dicomDataset.getInt(Tag.InstanceNumber, 0);
        }
        /**
         * *************************************************
         * GET MANUFACTURER DETAILS
         */
        if (dicomDataset.containsValue(Tag.Manufacturer)) {
            manufacturer = dicomDataset.getString(Tag.Manufacturer, "");
        }
        if (dicomDataset.containsValue(Tag.ManufacturerModelName)) {
            manufacturerModelName = dicomDataset.getString(Tag.ManufacturerModelName, "");
        }
        if (dicomDataset.containsValue(Tag.ManufacturerModelVersion)) {
            manufacturerModelVersion = dicomDataset.getString(Tag.ManufacturerModelVersion, "");
        }
        /**
         * *************************************************
         * GET PATIENT DETAILS
         */
        if (dicomDataset.containsValue(Tag.PatientID)) {
            patientId = dicomDataset.getString(Tag.PatientID, "");
        }
        if (dicomDataset.containsValue(Tag.PatientName)) {
            patientName = dicomDataset.getString(Tag.PatientName, "");
        }
        if (dicomDataset.containsValue(Tag.PatientBirthDate)) {
            patientBirthDate = dicomDataset.getDate(Tag.PatientBirthDate);
        }
        if (dicomDataset.contains(Tag.PatientSex)) {
            patientSex = dicomDataset.getString(Tag.PatientSex, "");
        }
        /**
         * *************************************************
         * GET OTHER DETAILS
         */
        if (dicomDataset.contains(Tag.Modality)) {
            modality = dicomDataset.getString(Tag.Modality);
        }
        if (dicomDataset.contains(Tag.InstitutionName)) {
            institutionName = dicomDataset.getString(Tag.InstitutionName, "");
        }
        if (dicomDataset.contains(Tag.InstitutionAddress)) {
            institutionAddress = dicomDataset.getString(Tag.InstitutionAddress, "");
        }
        if (dicomDataset.contains(Tag.ReferringPhysicianName)) {
            referringPhysicianName = dicomDataset.getString(Tag.ReferringPhysicianName, "");
        }

        if (dicomDataset.contains(Tag.SOPInstanceUID)) {
            sopInstanceUID = dicomDataset.getString(Tag.SOPInstanceUID);
        }

        dicomDataset.clear();
        dicomDataset = null;
    }
    
    private Date attemptDateTimeRead(int dateTag, int timeTag) {
        if (dicomDataset.containsValue(dateTag)) {
            if (dicomDataset.containsValue(timeTag)) {
                // Return Date + Time if both are present
                return combineDateTime(dicomDataset.getDate(dateTag),dicomDataset.getDate(timeTag));
            }
            // Return only Date if no Time is present
            return dicomDataset.getDate(dateTag);
        }
        // Return null if Date is not present
        return null;
    }
    
    private static Date datePriorityChoice(Date... dateOptions) {
        return DateTimeUtil.datePriorityChoice(dateOptions);
    }
    
    private static Date combineDateTime(Date date, Date time) {
        return DateTimeUtil.combineDateTime(date, time);
    }
    
    /**
     * Determines if the given DicomFile has a blacklisted modality
     * @return true if the DicomFile's modality is in the blacklist configuration,
     * false otherwise.
     */
    public boolean isOfExcludedModality() {
        var excludedModalities = Configuration.getConfigurationInstance().getStringList(ConfigurationProperty.modalityBlacklist);
        var dicomModality = getModality();
        for (var dissalowedModality : excludedModalities)
            if (dicomModality.equals(dissalowedModality))
                return true;
        return false;
    }
}
