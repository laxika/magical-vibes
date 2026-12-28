package com.github.laxika.magicalvibes.e2e;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/** What the server has logged since the running scenario began. */
final class ServerLog extends AppenderBase<ILoggingEvent> {

    private static final ServerLog INSTANCE = new ServerLog();

    private final List<String> lines = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    private ServerLog() {
    }

    /** Begins to listen. Call it once the server has started, since that sets its logging up anew. */
    static void watch() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        INSTANCE.setContext(context);
        INSTANCE.start();
        context.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(INSTANCE);
    }

    static void clear() {
        synchronized (INSTANCE) {
            INSTANCE.lines.clear();
            INSTANCE.errors.clear();
        }
    }

    static List<String> lines() {
        synchronized (INSTANCE) {
            return List.copyOf(INSTANCE.lines);
        }
    }

    /** The lines logged as {@code ERROR}, each with its stack trace. */
    static List<String> errors() {
        synchronized (INSTANCE) {
            return List.copyOf(INSTANCE.errors);
        }
    }

    @Override
    protected void append(ILoggingEvent event) {
        String line = event.getInstant() + " " + event.getLevel() + " " + event.getLoggerName() + " - "
                + event.getFormattedMessage();
        if (event.getThrowableProxy() != null) {
            line += System.lineSeparator() + ThrowableProxyUtil.asString(event.getThrowableProxy());
        }
        synchronized (this) {
            lines.add(line);
            if (event.getLevel().isGreaterOrEqual(Level.ERROR)) {
                errors.add(line);
            }
        }
    }
}
