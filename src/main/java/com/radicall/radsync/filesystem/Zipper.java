/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.radicall.radsync.filesystem;

import java.io.File;
import java.nio.file.Path;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.exception.ZipException;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;

public class Zipper {

    private ZipParameters zipParameters;
    private ZipFile zipFile;

    public Zipper(String destinationFilePath) {
        File destinationFile = new File(destinationFilePath);
        this.init(destinationFile);
    }

    public Zipper(Path destinationFilePath) {
        File destinationFile = destinationFilePath.toFile();
        this.init(destinationFile);
    }

    public Zipper(File destinationFile) {
        this.init(destinationFile);
    }

    private void init(File destinationFile) {
        zipParameters = new ZipParameters();
        zipParameters.setCompressionMethod(CompressionMethod.DEFLATE);
        zipParameters.setCompressionLevel(CompressionLevel.ULTRA);
        this.zipFile = new ZipFile(destinationFile);
    }

    public boolean addFile(File file) throws ZipException {
        if (file.isFile()) {
            zipFile.addFile(file, zipParameters);
            return true;
        }
        return false;
    }
    
    public boolean addFile(String path) throws ZipException {
        zipFile.addFile(path);
        return true;
    }

    public boolean addDirectory(File directory) throws ZipException {
        if (directory.isDirectory()) {
            zipFile.addFolder(directory, zipParameters);
            return true;
        }
        return false;
    }

    public File getCompressedFile() {
        return zipFile.getFile();
    }

}
