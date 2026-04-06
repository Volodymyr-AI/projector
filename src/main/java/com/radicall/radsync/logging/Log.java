package com.radicall.radsync.logging;

import java.io.File;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.appender.rolling.DefaultRolloverStrategy;
import org.apache.logging.log4j.core.appender.rolling.TimeBasedTriggeringPolicy;

public class Log {

    private Logger logger;
    private LoggerConfig loggerConfig;

    public Log(Class<?> clazz) {
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        this.logger = LogManager.getLogger(clazz);
        this.loggerConfig = context.getConfiguration().getLoggerConfig(this.logger.getName());
    }

    public Log(Class<?> clazz, File file) {
        this(clazz);
        configureCustomFileAppender(file);
    }

    private void configureCustomFileAppender(File file) {
        if (file != null) {
            String filename = file.getName();
            LoggerContext context = (LoggerContext) LogManager.getContext(false);
            // Create the custom file appender
            RollingFileAppender customAppender
                    = RollingFileAppender.newBuilder()
                            .setName(file.getName())
                            .setLayout(PatternLayout.newBuilder()
                                    .withPattern("%d{MM/dd HH:mm:ss} %-5p %c %x - %m\\n")
                                    .build())
                            .withFileName(file.getAbsolutePath())
                            .withFilePattern("logs/" + filename + "-%d{yyyy-MM-dd}.log.gz")
                            .withPolicy(createTimeBasedTrigerringPolicy())
                            .withStrategy(createRollingStrategy(filename))
                            .build();

            customAppender.start();
            this.loggerConfig.getAppenders().keySet().forEach(this.loggerConfig::removeAppender);
            this.loggerConfig.addAppender(customAppender, null, null);
            this.loggerConfig.setAdditive(false);

            context.updateLoggers();
        }
    }

    private DefaultRolloverStrategy createRollingStrategy(String filename) {
        String pattern = "logs/" + filename + "-%d{yyyy-MM-dd}.log.gz";
        return DefaultRolloverStrategy.newBuilder()
                .withMax("20")
                .withTempCompressedFilePattern(pattern)
                .build();
    }

    private TimeBasedTriggeringPolicy createTimeBasedTrigerringPolicy() {
        return TimeBasedTriggeringPolicy
                .newBuilder()
                .withInterval(1)
                .withModulate(true)
                .build();
    }

    public void info(String message) {
        this.logger.info(message);
    }

    public void debug(String message) {
        this.logger.debug(message);
    }

    public void error(String message) {
        this.logger.error(message);
    }

    public void error(String message, Throwable throwable) {
        this.logger.error(message, throwable);
    }

    public void warn(String message) {
        this.logger.warn(message);
    }

    public void close() {
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        this.loggerConfig.getAppenders().keySet().forEach(this.loggerConfig::removeAppender);
        context.updateLoggers();
    }
}
