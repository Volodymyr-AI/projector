package com.radicall.radsync.dicom;

import com.radicall.radsync.dicom.impl.DicomStudyPersistence;
import com.radicall.radsync.enums.ProcessStatus;
import static com.radicall.radsync.enums.ProcessStatus.SCANNING;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * @author Mark
 */
public class DicomStudy implements DicomStudyPersistence {

    @Getter
    @Setter
    private int id;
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
    private int dicomCount = 0;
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
    private String institutionName;
    @Getter
    @Setter
    private String institutionAddress;
    @Getter
    @Setter
    private String referringPhysicianName;
    @Getter
    @Setter
    private int worklistId;
    @Getter
    @Setter
    private DicomStudyMeta meta;
    @Getter
    @Setter
    private ProcessStatus status;
    @Getter
    @Setter
    private List<String> paths = new ArrayList<>();
    @Getter
    @Setter
    private List<String> dicoms = new ArrayList<>();
    @Getter
    @Setter
    private String zipPath;
    @Getter
    @Setter
    private String s3Object;

    @Getter
    @Setter
    private String link;

    /**
     *
     * @param studyInstanceUID
     */
    public DicomStudy(String studyInstanceUID) {
        this(studyInstanceUID, SCANNING);
    }

    /**
     *
     * @param studyInstanceUID
     * @param status
     */
    public DicomStudy(
            String studyInstanceUID,
            ProcessStatus status
    ) {
        super();
        this.studyInstanceUID = studyInstanceUID;
        this.status = status;

    }

    public DicomStudy(
            String studyInstanceUID,
            Date studyDate,
            Date studyDateTime,
            Date acquisitionDateTime,
            Date contentDateTime,
            Date seriesDateTime,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            Date patientBirthDate,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            ProcessStatus status,
            DicomStudyMeta meta
    ) {
        this.studyInstanceUID = studyInstanceUID;
        this.studyDate = studyDate;
        this.studyDateTime = studyDateTime;
        this.acquisitionDateTime = acquisitionDateTime;
        this.contentDateTime = contentDateTime;
        this.seriesDateTime = seriesDateTime;
        this.manufacturer = manufacturer;
        this.manufacturerModelName = manufacturerModelName;
        this.manufacturerModelVersion = manufacturerModelVersion;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientBirthDate = patientBirthDate;
        this.patientSex = patientSex;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.referringPhysicianName = referringPhysicianName;
        this.status = status;
        this.meta = meta;
        this.dicomCount = 0;
    }

    public DicomStudy(
            int id,
            String studyInstanceUID,
            Date studyDate,
            Date studyDateTime,
            Date acquisitionDateTime,
            Date contentDateTime,
            Date seriesDateTime,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            Date patientBirthDate,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            List<String> paths,
            ProcessStatus status,
            DicomStudyMeta meta
    ) {
        this.id = id;
        this.studyInstanceUID = studyInstanceUID;
        this.studyDate = studyDate;
        this.studyDateTime = studyDateTime;
        this.acquisitionDateTime = acquisitionDateTime;
        this.contentDateTime = contentDateTime;
        this.seriesDateTime = seriesDateTime;
        this.manufacturer = manufacturer;
        this.manufacturerModelName = manufacturerModelName;
        this.manufacturerModelVersion = manufacturerModelVersion;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientBirthDate = patientBirthDate;
        this.patientSex = patientSex;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.referringPhysicianName = referringPhysicianName;
        this.paths = paths;
        this.status = status;
        this.meta = meta;
        this.dicomCount = 1;
    }

    public DicomStudy(
            int id,
            String studyInstanceUID,
            Date studyDate,
            Date studyDateTime,
            Date acquisitionDateTime,
            Date contentDateTime,
            Date seriesDateTime,
            String manufacturer,
            String manufacturerModelName,
            String manufacturerModelVersion,
            String patientId,
            String patientName,
            Date patientBirthDate,
            String patientSex,
            String institutionName,
            String institutionAddress,
            String referringPhysicianName,
            int worklistId,
            List<String> dicoms,
            List<String> paths,
            ProcessStatus status,
            DicomStudyMeta meta,
            String zipPath,
            String s3Object,
            String link
    ) {
        this.id = id;
        this.studyInstanceUID = studyInstanceUID;
        this.studyDate = studyDate;
        this.studyDateTime = studyDateTime;
        this.acquisitionDateTime = acquisitionDateTime;
        this.contentDateTime = contentDateTime;
        this.seriesDateTime = seriesDateTime;
        this.manufacturer = manufacturer;
        this.manufacturerModelName = manufacturerModelName;
        this.manufacturerModelVersion = manufacturerModelVersion;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientBirthDate = patientBirthDate;
        this.patientSex = patientSex;
        this.institutionName = institutionName;
        this.institutionAddress = institutionAddress;
        this.referringPhysicianName = referringPhysicianName;
        this.worklistId = worklistId;
        this.dicoms = dicoms;
        this.paths = paths;
        this.status = status;
        this.meta = meta;
        this.zipPath = zipPath;
        this.s3Object = s3Object;
        this.link = link;
        this.dicomCount = dicoms.size();
    }
}
