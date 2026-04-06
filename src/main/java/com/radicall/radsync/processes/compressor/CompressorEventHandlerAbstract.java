package com.radicall.radsync.processes.compressor;

import java.io.File;

/**
 *
 * @author Mark
 */
public abstract class CompressorEventHandlerAbstract {

    public abstract void onAddFileSuccess(File file, int index, int total);

    public abstract void onAddFileFailed(File file, int index, int total, Throwable throwable);

    public abstract void onCompressionComplete(File file);
    
    public abstract void onCompressionFailed(Throwable exception);
}
