package com.github.laxika.magicalvibes.ai;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.FileAppender;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The log of one fuzz game in a file of its own. Games run side by side, so on the console their lines would be mixed;
 * only the log of a game that failed is worth reading, and {@link #printTo} puts that one there in one piece.
 */
final class FuzzGameLog implements AutoCloseable {

    private static final String PATTERN = "%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} -- %msg%n";

    /** Held to start and stop an appender: Logback notes the files in use in a map that is not thread-safe. */
    private static final Object APPENDER_LOCK = new Object();

    private final Path file;
    private final FileAppender<ILoggingEvent> appender = new FileAppender<>();

    /** Starts to record every line that concerns the game. */
    FuzzGameLog(FuzzGameThreads threads) {
        try {
            file = Files.createTempFile(threads.pollingThread() + "-", ".log");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // For a run that is interrupted, which closes no log
        file.toFile().deleteOnExit();
        Logger root = root();
        LoggerContext context = root.getLoggerContext();

        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(context);
        encoder.setPattern(PATTERN);
        encoder.start();

        Filter<ILoggingEvent> ownLines = new Filter<>() {
            @Override
            public FilterReply decide(ILoggingEvent event) {
                return threads.concerns(event.getThreadName()) ? FilterReply.NEUTRAL : FilterReply.DENY;
            }
        };
        ownLines.start();

        appender.setContext(context);
        appender.setName(file.getFileName().toString());
        appender.setFile(file.toString());
        appender.setEncoder(encoder);
        appender.setImmediateFlush(false);
        appender.addFilter(ownLines);
        synchronized (APPENDER_LOCK) {
            appender.start();
        }
        root.addAppender(appender);
    }

    /** Stops recording and copies the whole log to {@code out}. */
    void printTo(PrintStream out) throws IOException {
        stop();
        Files.copy(file, out);
        out.flush();
    }

    /** Stops recording and deletes the file. */
    @Override
    public void close() throws IOException {
        stop();
        Files.deleteIfExists(file);
    }

    private void stop() {
        root().detachAppender(appender);
        synchronized (APPENDER_LOCK) {
            appender.stop();
        }
    }

    private static Logger root() {
        return (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    }
}
