package com.radicall.radsync.processes;

import com.radicall.radsync.GlobalVariables;
import com.radicall.radsync.HeartBeatService;
import com.radicall.radsync.filesystem.DirectoryParser;
import com.radicall.radsync.filesystem.FileWatcherV3;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.processes.cleanup.CleanupProcessor;
import com.radicall.radsync.processes.compressor.CompressorTaskProcessor;
import com.radicall.radsync.processes.dicomaggregator.DicomStudyAggregratorProcessor;
import com.radicall.radsync.processes.filereader.FileTaskProcessor;
import com.radicall.radsync.processes.uploader.UploaderTaskProcessor;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import com.radicall.radsync.util.enums.ProcessType;
import static com.radicall.radsync.util.enums.ProcessType.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Contains methods for managing threads and processes created by Sync.
 * Stores all Sync processes, the main scheduled Executor, HeartBeatService, and
 * the global shutdown hook.
 * @author Ihor
 */
public class ThreadManager {
    private static final Log log = new Log(ThreadManager.class);
    private static final int EXECUTOR_THREADS = 2;
    private static final long HEARTBEAT_DELAY = 60 * 10; // 10 minutes
    private static final Map<ProcessType, Class> THREAD_CLASS_MAP = new EnumMap<>(ProcessType.class);
    static {
        THREAD_CLASS_MAP.put(FILE_WATCHER, FileWatcherV3.class);
        THREAD_CLASS_MAP.put(FILE_PROCESSOR, FileTaskProcessor.class);
        THREAD_CLASS_MAP.put(AGGREGATOR, DicomStudyAggregratorProcessor.class);
        THREAD_CLASS_MAP.put(COMPRESSOR, CompressorTaskProcessor.class);
        THREAD_CLASS_MAP.put(UPLOADER, UploaderTaskProcessor.class);
        THREAD_CLASS_MAP.put(CLEANUP, CleanupProcessor.class);
    }
    
    private static final Map<ProcessType, ProcessThread> threads = new EnumMap<>(ProcessType.class);
    private static ScheduledExecutorService scheduledExecutorService;
    private static HeartBeatService heartBeatService;
    private static Thread globalShutdownHook;
    
    public static void initialize() {
        Thread.setDefaultUncaughtExceptionHandler(new ThreadExceptionHandler());
        scheduledExecutorService = Executors.newScheduledThreadPool(EXECUTOR_THREADS);
        globalShutdownHook = createShutdownHook();
        Runtime.getRuntime().addShutdownHook(globalShutdownHook);
    }
    
    public static void startThreadsDefault() {
        initHeartBeat();
        initFileWatcher();
        
        initThread(FILE_PROCESSOR);
        initThread(AGGREGATOR);
        initThread(COMPRESSOR);
        initThread(UPLOADER);
        initThread(CLEANUP);
    }
    
    /**
     * Shuts down all active threads, the Executor, and the HeartBeatService.
     */
    public static void shutdownAll() {
        for (ProcessType type : threads.keySet())
            shutdownProcess(type);
        shutdownExecutor();
        heartBeatService = null;
    }
    
    /**
     * Shuts down thread associated with a given ProcessType. Does nothing
     * if thread does not exist.
     * @param threadType ProcessType of the target thread.
     */
    public static void shutdownProcess(ProcessType threadType) {
        ProcessThread process = threads.get(threadType);
        if (process == null)
            return;
        process.stop();
        threads.remove(threadType);
    }
    
    /**
     * Schedules a Runnable task to execute every given interval after a given 
     * initial delay. New timer starts once the previous task has finished
     * execution.
     * @param runnable Task to execute.
     * @param initialDelaySeconds Initial execution delay.
     * @param delaySeconds Delay between each execution, in seconds.
     */
    public static void scheduleWithFixedDelay(Runnable runnable, long initialDelaySeconds, long delaySeconds) {
        scheduledExecutorService.scheduleWithFixedDelay(runnable, initialDelaySeconds, delaySeconds, TimeUnit.SECONDS);
    }
    
    /**
     * Schedules a Runnable task to execute once after a delay.
     * @param runnable Task to execute.
     * @param delaySeconds Execution delay.
     */
    public static void schedule(Runnable runnable, long delaySeconds) {
        scheduledExecutorService.schedule(runnable, delaySeconds, TimeUnit.SECONDS);
    }
    
    /**
     * Initializes a thread of a given ProcessType.
     * @param threadType ProcessType of a thread.
     * @return True if thread has been initialized, False otherwise.
     */
    public static boolean initThread(ProcessType threadType) {
        if (threads.get(threadType) != null) {
            log.warn("Attempting to re-initialize an already running thread. Ignoring.");
            return false;
        }
        
        var threadClass = THREAD_CLASS_MAP.get(threadType);
        if (!Runnable.class.isAssignableFrom(threadClass)) {
            log.error("Thread not initialized: class is not runnable (" + threadType.name() + " : " + threadClass.getName());
            return false;
        }
        
        var availableConstructors = threadClass.getConstructors();
        if (availableConstructors.length < 1) {
            log.error("Thread not initialized: class has no public constructors (" + threadType.name() + " : " + threadClass.getName());
            return false;
        }
        if (availableConstructors.length > 1) {
            log.warn("Thread class contains multiple public constructors (" + threadType.name() + " : " + threadClass.getName());
        }
        
        Runnable newRunnable = null;
        var constructor = availableConstructors[0];
        try {
            newRunnable = (Runnable)(constructor.newInstance());
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException ex) {
            log.error("Thread initialization failure", ex);
        }
        if (newRunnable == null) {
            return false;
        }
        
        ProcessThread newProcess = new ProcessThread(
                newRunnable,
                reflectShutdownHook(newRunnable)
        );
        threads.put(threadType, newProcess);
        newProcess.start();
        return true;
    }
    
    private static void shutdownExecutor() {
        if (scheduledExecutorService == null)
            return;
        scheduledExecutorService.shutdown();
        scheduledExecutorService = null;
    }
    
    /**
     *  FileWatcher initialization based on a config flag.
     */
    private static void initFileWatcher() {
        boolean fileWatcherEnabled = GlobalVariables.getConfig().getBoolean(ConfigurationProperty.fileWatcherEnabled);
        if (fileWatcherEnabled) {
            // If FileWatcher is enabled: initialize it and perform startup scan only once
            initThread(FILE_WATCHER);
            // Schedule 1 scan to be performed in 20 seconds
            scheduledExecutorService.schedule(DirectoryParser::defaultScan, 20, TimeUnit.SECONDS);
        } else {
            // If FileWatcher is disabled: perform a watch directory scan every 30 minutes
            // (more accurate: 30 minutes after the last scan is finished)
            scheduledExecutorService.scheduleWithFixedDelay(DirectoryParser::defaultScan, 0, 30, TimeUnit.MINUTES);
        }
    }
    
    private static void initHeartBeat() {
        heartBeatService = new HeartBeatService();
        scheduleWithFixedDelay(heartBeatService::sendHeartBeat,HEARTBEAT_DELAY,HEARTBEAT_DELAY);
    }
    
    /**
     * Creates a Runnable that executes a stop() method of an input Runnable, if
     * such method exists and is accessible.
     * @param runnable Runnable with a stop() method
     * @return A new Runnable that executes a stop() method of the input Runnable,
     * or null if such method does not exist or is inaccessible.
     */
    private static Runnable reflectShutdownHook(Runnable runnable) {
        Method stopMethod;
        Class runnableClass = runnable.getClass();
        try {
            stopMethod = runnableClass.getMethod("stop");
        } catch (NoSuchMethodException ex) {
            log.warn("No shutdown method exists for " + runnableClass.getName());
            return null;
        }
        
        boolean canAccess = stopMethod.canAccess(runnable);
        int paramCount = stopMethod.getParameterCount();
        if (!canAccess || paramCount != 0)
            return null;
        
        return () -> {
            try {
                stopMethod.invoke(runnable);
            } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException ex) {
                log.warn("Shutdown hook error: " + ex.toString());
            }
        };
    }
    
    /**
     * Creates a Thread to be used as a Sync-Service shutdown hook.
     * @return A new shutdown hook thread.
     */
    private static Thread createShutdownHook() {
        return new Thread() {
          @Override
          public void run() {
              log.debug("Shutting down processes");
              shutdownAll();
          }
        };
    }
}
