/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.radicall.radsync.model;

import com.radicall.radsync.enums.ProcessStatus;
import java.util.ArrayList;
import java.util.Date;

/**
 *
 * @author Warren - Work
 */
public class DicomLiteModel {

    private String studyUid;

    private ArrayList<String> studyFileList;
    private ArrayList<String> dicomStudySOPInstanceUidList;
    private ProcessStatus dicomModelStatus;
    private String patientName;
    private int count;

    public DicomLiteModel(String studyUid, ArrayList<String> studyFileList, ArrayList<String> dicomStudySOPInstanceUidList, ProcessStatus dicomModelStatus) {
        this.studyUid = studyUid;
        this.studyFileList = studyFileList;
        this.dicomModelStatus = dicomModelStatus;
        this.dicomStudySOPInstanceUidList = dicomStudySOPInstanceUidList;
    }

    public DicomLiteModel(String studyUid, ArrayList<String> studyFileList, ArrayList<String> dicomStudySOPInstanceUidList, ProcessStatus dicomModelStatus, String patientName) {
        this.studyUid = studyUid;
        this.studyFileList = studyFileList;
        this.dicomModelStatus = dicomModelStatus;
        this.dicomStudySOPInstanceUidList = dicomStudySOPInstanceUidList;
        this.patientName = patientName;
    }


    public DicomLiteModel(String studyUid, ProcessStatus dicomModelStatus, String patientName) {
        this.studyUid = studyUid;
        studyFileList = new ArrayList<String>();
        dicomStudySOPInstanceUidList = new ArrayList<>();
        this.dicomModelStatus = dicomModelStatus;
        this.patientName = patientName;
    }

    public int getCount() {
        return dicomStudySOPInstanceUidList.size();

    }

    public boolean setDicomStudySOPInstanceUidList(ArrayList<String> dicomStudySOPInstanceUidList) {
        this.dicomStudySOPInstanceUidList = dicomStudySOPInstanceUidList;
        return true;
    }

    public ArrayList<String> getDicomStudySOPInstanceUidList() {
        return dicomStudySOPInstanceUidList;
    }

    public boolean addDicomStudySOPInstanceUid(String dicomStudySOPInstanceUid) {
        if (!dicomStudySOPInstanceUidExistsInList(dicomStudySOPInstanceUid)) {
            dicomStudySOPInstanceUidList.add(dicomStudySOPInstanceUid);
            return true;
        }
        return false;

    }

    public String getDicomStudySOPInstanceUidList(int index) {
        return dicomStudySOPInstanceUidList.get(index);
    }

    public boolean dicomStudySOPInstanceUidExistsInList(String studyFile) {
        return dicomStudySOPInstanceUidList.contains(studyFile);
    }

    public boolean setStudyFileList(ArrayList<String> studyFileList) {
        this.studyFileList = studyFileList;
        return true;
    }

    public ArrayList<String> getStudyFileList() {
        return studyFileList;
    }

    public boolean addStudyFile(String studyFile) {
        if (!studyFileExistsInList(studyFile)) {
            studyFileList.add(studyFile);

            return true;
        }
        return false;
    }

    public String getStudyFile(int index) {
        return studyFileList.get(index);
    }

    public boolean studyFileExistsInList(String studyFile) {
        return studyFileList.contains(studyFile);
    }

    public void setStudyInstanceUID(String studyUid) {
        this.studyUid = studyUid;
    }

    public String getStudyInstanceUID() {
        return studyUid;
    }

    public void setProcessStatus(ProcessStatus dicomModelStatus) {
        this.dicomModelStatus = dicomModelStatus;
    }

    public ProcessStatus getProcessStatus() {
        return dicomModelStatus;
    }

    public boolean dicomStudyContainsFile(String dicomFilePath) {
        return studyFileList.contains(dicomFilePath);
    }

    public String getStudyUid() {
        return studyUid;
    }

    public ProcessStatus getDicomModelStatus() {
        return dicomModelStatus;
    }

    public String getPatientName() {
        return patientName;
    }

}
