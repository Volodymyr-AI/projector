package com.radicall.radsync.processes;

import com.radicall.radsync.logging.Log;
import lombok.Getter;
import lombok.Setter;

/**
 * A class that represents a running thread of a Sync process.
 * @author Ihor
 */
public class ProcessThread {
    private static final Log log = new Log(ProcessThread.class);
    
    @Getter
    private Thread thread;
    @Getter
    private Runnable runnable;
    @Setter
    private Runnable shutdownHook;
    @Getter
    private String name;
    
    public ProcessThread(Runnable runnable) {
        this(runnable, null);
    }
    
    public ProcessThread(Runnable runnable, Runnable shutdownHook) {
        this.runnable = runnable;
        name  = runnable.getClass().getSimpleName();
        thread = new Thread(runnable);
        thread.setName(name);
        this.shutdownHook = shutdownHook;
    }
    
    public void start() {
        log.info("Starting process: " + name);
        thread.start();
    }
    
    public void stop() {
        log.info("Shutting down process: " + name);
        if (shutdownHook != null)
            shutdownHook.run();
        thread = null;
        runnable = null;
        shutdownHook = null;
    }
}
