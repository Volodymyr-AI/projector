package com.radicall.radsync.filesystem;

import com.radicall.radsync.GlobalVariables;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.processes.filereader.SynchronizedFileQueue;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import com.sun.nio.file.ExtendedWatchEventModifier;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.ProviderMismatchException;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * This class serves as a service designed to watch for files created in the
 * watch directory.
 *
 * @author Warren - Work
 */
public class FileWatcherV3 implements Runnable {
    private static final Log log = new Log(FileWatcherV3.class);
    private static final Configuration config = GlobalVariables.getConfig();
    private static boolean isRunning = false;
    


    private boolean runWatcher = true;
    private final ExecutorService executorService;

    public FileWatcherV3() {
        this.executorService = Executors.newFixedThreadPool(5);
    }

    /**
     * *
     * Method safely stops the main thread.
     */
    public void stop() {
        runWatcher = false;
    }

    @Override
    public void run() {
        log.info("STARTED");
        try {
            String path = config.getString(ConfigurationProperty.watchDir);
            Path directory = Paths.get(path);
            WatchService watcher = directory.getFileSystem().newWatchService();
            WatchEvent.Kind<?>[] events = new WatchEvent.Kind[]{StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY};
            WatchEvent.Modifier[] modifiers = new WatchEvent.Modifier[]{ExtendedWatchEventModifier.FILE_TREE};
            if (watcher == null) {
                throw new NullPointerException();
            }
            if (!(watcher instanceof WatchService)) {
                throw new ProviderMismatchException();
            }
            final int ml = modifiers.length;
            if (ml > 0) {
                modifiers = Arrays.copyOf(modifiers, ml);
                int i = 0;
                while (i < ml) {
                    if (modifiers[i++] == ExtendedWatchEventModifier.FILE_TREE) {
                        break;
                    }
                }
            }

            try {
                directory.register(watcher, events, modifiers);
            } catch (IOException ex) {
                log.error(ex.getMessage(), ex);
            }

            while (runWatcher) {
                try {
                    WatchKey key = watcher.poll(5, TimeUnit.SECONDS);

                    if (key == null) {
                        continue;
                    }
                    List<WatchEvent<?>> polledEvents = key.pollEvents();

                    executorService.submit(() -> processEvent(polledEvents.stream().collect(Collectors.toList()), directory));
                    key.reset();
                } catch (NullPointerException ex) {
                    log.error(ex.getMessage(), ex);
                }
            }
            isRunning = true;
        } catch (IOException | InterruptedException | NullPointerException | ProviderMismatchException ex) {
            log.error(ex.getMessage(), ex);
        }
        log.info("STOPPED");
    }

    /**
     * Method designed to be called asynchronously process EventLists
     * @param eventList - The EventList to be processed
     * @param directory - The Directory of the parent Event
     */
    private void processEvent(List<WatchEvent<?>> eventList, Path directory) {
        for (WatchEvent<?> event : eventList) {
            @SuppressWarnings("rawtypes")
            WatchEvent.Kind kind = event.kind();

            Path name = ((Path) event.context());
            Path path = directory.resolve(name);
            String pathStr = path.toString();
            if (kind == StandardWatchEventKinds.OVERFLOW) {
                log.debug(kind.toString());
                continue;
            }

            //Handles Cut/Paste events with Directories and Sub Directories;
            if (kind == StandardWatchEventKinds.ENTRY_CREATE && (Files.isDirectory(path))) {
                try {
                    Files.walkFileTree(path, new SimpleFileVisitor<Path>() {
                        @Override
                        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                            SynchronizedFileQueue.getInstance().addFileTaskModel(file.toString());
                            return FileVisitResult.CONTINUE;
                        }
                    });
                } catch (IOException ex) {
                    log.error(ex.getMessage(), ex);
                }
                continue;
            }

            //Handles File Creation Events (Sans Cut/Paste)
            if (kind == StandardWatchEventKinds.ENTRY_CREATE && (!Files.isDirectory(path))) {
                SynchronizedFileQueue.getInstance().addFileTaskModel(pathStr);
                continue;
            }

            //Handles Ongoing File Creation Events
            if (kind == StandardWatchEventKinds.ENTRY_MODIFY && (!Files.isDirectory(path))) {
                SynchronizedFileQueue.getInstance().addFileTaskModel(pathStr);
                continue;
            }
        }
    }

    public static boolean isRunning() {
        return FileWatcherV3.isRunning;
    }
}
