package com.radicall.radsync.processes.compressor;

import com.radicall.radsync.logging.Log;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.exception.ZipException;

/**
 *
 * @author Mark
 */
public class Compressor {

    private final Log log = new Log(Compressor.class);
    private final List<CompressorEventHandlerAbstract> eventHandlers;
    private final List<File> files = new ArrayList<>();
    private final ZipParameters zipParameters;
    private final ZipFile zipFile;
    public boolean allowDuplicates = false;

    public Compressor(File destinationFile) {
        this.eventHandlers = new ArrayList<>();
        zipParameters = new ZipParameters();
        zipParameters.setCompressionMethod(CompressionMethod.DEFLATE);
        zipParameters.setCompressionLevel(CompressionLevel.ULTRA);
        this.zipFile = new ZipFile(destinationFile);
    }

    public void addFile(File file) {
        this.files.add(file);
    }

    public void addFiles(File[] files) {
        this.files.addAll(Arrays.asList(files));
    }

    public void compress() {
        if (!allowDuplicates)
            removeDuplicates();

        int total = files.size();
        for (int i = 0; i < total; i++) {
            File file = files.get(i);
            int file_total = total - 1;
            
            if (file.isFile()) {
                try {
                    zipFile.addFile(file, zipParameters);
                    fireAddFileSuccess(file, i, file_total);
                } catch (ZipException ex) {
                    fireAddFileFailed(file, i, file_total, ex);
                }
            }
            else fireAddFileFailed(file, i, file_total,new FileNotFoundException(file.getPath()));
        }
        File resultFile = zipFile.getFile();
        if (resultFile.isFile())
            fireCompressionComplete(resultFile);
        else
            fireCompressionFailed(new FileNotFoundException(resultFile.getPath()));
    }
    
    private void removeDuplicates() {
        HashSet<String> filenames = new HashSet<>();
        Iterator<File> it = files.iterator();
        int count = 0;
        while (it.hasNext()) {
            File file = it.next();
            String filename = file.getName();
            if (!filenames.add(filename)) {
                // Remove file from the list if a duplicate exists
                it.remove();
                count++;
            }
        }
        if (count > 0)
            log.warn("Duplicates detected: " + count + " files ignored");
    }

    public void addEventHandler(CompressorEventHandlerAbstract eventHandler) {
        this.eventHandlers.add(eventHandler);
    }

    public void fireAddFileSuccess(File file, int index, int total) {
        this.eventHandlers.forEach(((CompressorEventHandlerAbstract eventHandler) -> {
            eventHandler.onAddFileSuccess(file, index, total);
        }));
    }

    public void fireAddFileFailed(File file, int index, int total, Throwable throwable) {
        this.eventHandlers.forEach(((CompressorEventHandlerAbstract eventHandler) -> {
            eventHandler.onAddFileFailed(file, index, total, throwable);
        }));
    }

    public void fireCompressionComplete(File file) {
        this.eventHandlers.forEach(((CompressorEventHandlerAbstract eventHandler) -> {
            eventHandler.onCompressionComplete(file);
        }));
    }
    
    public void fireCompressionFailed(Throwable exception) {
        this.eventHandlers.forEach(((CompressorEventHandlerAbstract eventHandler) -> {
            eventHandler.onCompressionFailed(exception);
        }));
    }

}
