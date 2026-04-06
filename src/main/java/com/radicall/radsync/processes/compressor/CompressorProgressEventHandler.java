package com.radicall.radsync.processes.compressor;

import java.io.File;
import com.radicall.radsync.logging.Log;
import java.io.FileNotFoundException;

/**
 *
 * @author Mark
 */
public class CompressorProgressEventHandler extends CompressorEventHandlerAbstract {

    private final Log log = new Log(CompressorProgressEventHandler.class);
    private final String studyInstanceUID;

    public CompressorProgressEventHandler(CompressorTaskModel taskModel) {
        this.studyInstanceUID = taskModel.getStudyInstanceUid();
    }

    @Override
    public void onAddFileSuccess(File file, int index, int total) {
        log.debug(studyInstanceUID + "[" + index + "/" + total + "]: completed (" + file.getName() + ")");
    }

    @Override
    public void onAddFileFailed(File file, int index, int total, Throwable throwable) {
        //log.error(studyInstanceUID + "[" + index + "/" + total + "]: failed (" + file.getName() + ")", throwable);
        
        String logMessage = "Compressor failed to add file [" + index + "/" + total + "]";
        
        if (throwable instanceof FileNotFoundException) {
            logMessage += ": file does not exist";
            logMessage += " (" + file.getPath() + ")";
            log.warn(logMessage);
        } else {
            logMessage += ": " + throwable.toString();
            logMessage += " (" + file.getPath() + ")";
            log.warn(logMessage);
        }
    }

    @Override
    public void onCompressionComplete(File file) {
        // Unused
    }
    
    @Override
    public void onCompressionFailed(Throwable exception) {
        // Unused
    }
    
}
