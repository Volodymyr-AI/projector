package com.radicall.radsync.processes;

import com.radicall.radsync.logging.Log;
import java.lang.Thread.UncaughtExceptionHandler;

/**
 *
 * @author Ihor
 */
public class ThreadExceptionHandler implements UncaughtExceptionHandler {
    private static final Log log = new Log(ThreadExceptionHandler.class);

    @Override
    public void uncaughtException(Thread thread, Throwable exception) {
        String logMessage = "Uncaught exception in " + thread.getName();
        log.error(logMessage,exception);
    }
}
