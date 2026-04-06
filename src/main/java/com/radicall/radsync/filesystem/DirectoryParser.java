package com.radicall.radsync.filesystem;

import com.radicall.radsync.processes.filereader.SynchronizedFileQueue;
import com.radicall.radsync.logging.Log;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.util.DateTimeUtil;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import com.radicall.radsync.util.FileUtil;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * The DirectoryParser class is responsible for performing actions on all files
 * within a given directory that match a given condition.
 * 
 * The scan() method performs a Files.walkFileTree() on a given RootDirectory
 * and calls a FileAction lambda for every file in the tree that matched a
 * FileCondition lambda. If the file tree walk throws no exceptions - it also
 * runs a single PostTreeWalkSuccessAction lambda afterwards.
 * 
 * Includes default lambdas for generic scans, and allows to set lambdas for a
 * custom scan.
 * 
 * @author Ihor
 */
public class DirectoryParser {
    private static final Log log = new Log(DirectoryParser.class);
    
    private final Path rootDirectory;
    private final BiFunction<BasicFileAttributes, Path, Boolean> fileCondition;
    private final Consumer<Path> fileAction;
    private final Runnable postTreeWalkSuccessAction;
    
    /**
     * Constructs a default DirectoryParser:
     * <ul><li><b>rootDirectory</b> is watch directory;</li>
     * <li><b>fileCondition</b> checks for path, extension, and if file was created after
     * SavePoint timestamp;</li>
     * <li><b>fileAction</b> adds file to the {@link SynchronizedFileQueue};</li>
     * <li><b>postTreeWalkSuccessAction</b> updates SavePoint timestamp to the system time
     * of this object's initialization</li></ul>
     */
    public DirectoryParser() {
        this.rootDirectory = getWatchDirectory();
        this.fileCondition = getDefaultFileCondition();
        this.fileAction = getDefaultFileAction();
        this.postTreeWalkSuccessAction = getDefaultPostTreeWalkSuccessAction();
    }

    /**
     * Constructs a DirectoryParser with given parameters. If the given parameter
     * is null - it is replaced with a default parameter.
     * @param rootDirectory Path to use as a root directory during scan()
     * @param fileCondition FileCondition that will be used during scan()
     * @param fileAction FileAction that will be used during scan()
     * @param postTreeWalkSuccessAction Runnable to run if walkFileTree throws
     * no exceptions during scan()
     */
    public DirectoryParser(Path rootDirectory, BiFunction<BasicFileAttributes, Path, Boolean> fileCondition, Consumer<Path> fileAction, Runnable postTreeWalkSuccessAction) {
        this.rootDirectory = (rootDirectory != null) ? rootDirectory : getWatchDirectory();
        this.fileCondition = (fileCondition != null) ? fileCondition : getDefaultFileCondition();
        this.fileAction = (fileAction != null) ? fileAction : getDefaultFileAction();
        this.postTreeWalkSuccessAction = (postTreeWalkSuccessAction != null) ? postTreeWalkSuccessAction : getDefaultPostTreeWalkSuccessAction();
    }
    
    /**
     * Performs a directory scan based on the parameters of this DirectoryParser:
     * for all files within a FileTree starting from the <b>rootDirectory</b> performs a
     * <b>fileAction</b> on every file that passes a <b>fileCondition</b>, and
     * runs a <b>postTreeWalkSuccessAction</b> if no exceptions were thrown during
     * walkFileTree().
     * @return True if no exceptions were thrown during walkFileTree() execution,
     * False otherwise.
     */
    public boolean scan() {
        log.info("Directory scan started at " + rootDirectory.toString());
        try {
            Files.walkFileTree(rootDirectory, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) {
                    if (fileCondition.apply(attrs,path))
                        fileAction.accept(path);
                    return FileVisitResult.CONTINUE;
                }
            });
            postTreeWalkSuccessAction.run();
        } catch (IOException ex) {
            //Expected throws: AccessDeniedException, FileSystemException, NoSuchFileException
            log.error(ex.getMessage(), ex);
            return false;
        }
        return true;
    }
    
    /**
     * Performs a directory scan using a new DirectoryParser object with default
     * parameters (see {@link #DirectoryParser()})
     */
    public static void defaultScan() {
        new DirectoryParser().scan();
    }
    
    private static Path getWatchDirectory() {
        return FileUtil.getWatchDirectory();
    }

    private static long getSavePoint() {
        return DateTimeUtil.getSavePoint();
    }
    
    /**
     * @return A BiFunction that accepts BasicFileAttributes and Path of a file
     * as arguments, and returns true if file was created after SavePoint
     * timestamp, and if file passes {@link FileUtil#isValidExtension file extension check}
     * and {@link FileUtil#isValidPath file path validity check}
     */
    private static BiFunction<BasicFileAttributes, Path, Boolean> getDefaultFileCondition() {
        long scanSavePoint = getSavePoint();
        return (attrs, path) -> {
            long fileCreateTime = attrs.creationTime().toMillis();
            if (fileCreateTime < scanSavePoint)
                return false;
            
            if (!FileUtil.isValidExtension(path))
                return false;
            if (!FileUtil.isValidPath(path)) 
                return false;

            return true;
        };
    }
    
    /**
     * @return A Consumer that accepts Path of a file as argument and adds given
     * file to the {@link SynchronizedFileQueue}
     */
    private static Consumer<Path> getDefaultFileAction() {
        return (path) -> {
            SynchronizedFileQueue.getInstance().addFileTaskModel(path.toString(), true);
            log.debug(path.toString() + " has been added to FIFO File Queue.");
        };
    }
    
    /**
     * @return A Runnable that updates SavePoint timestamp to the system time of
     * the call of this function
     */
    private static Runnable getDefaultPostTreeWalkSuccessAction() {
        return () -> {
            DateTimeUtil.updateSavePoint();
            log.info("Directory scan finished");
        };
    }
}
