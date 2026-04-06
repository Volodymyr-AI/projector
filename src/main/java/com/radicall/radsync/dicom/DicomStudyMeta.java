package com.radicall.radsync.dicom;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Mark
 */
public class DicomStudyMeta {
    
    private List<Integer> dicomFiles = new ArrayList<Integer>();
    
    public void setDicomFiles(List<Integer> dicomFiles) {
        this.dicomFiles = dicomFiles;
    }
    
    public List<Integer> getDicomFiles() {
        return dicomFiles;
    }
    
    public void addDicomFile(Integer dicomFileId) {
        dicomFiles.add(dicomFileId);
    }
}
