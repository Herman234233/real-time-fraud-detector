package com.herman.fraud.service;

import com.google.cloud.logging.*;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;

@Slf4j
public class LoggingService {

    private final Logging logging;

    public LoggingService() {
        LoggingOptions options = LoggingOptions.getDefaultInstance();
        this.logging = options.getService();
    }

    /**
     * Write a log to Google Logging immediately
     * @param logName category of log
     * @param message log message
     * @param severity log level
     */
    public void writeLog(String logName, String message, Severity severity) {
        LogEntry entry = LogEntry.newBuilder(Payload.StringPayload.of(message))
                .setSeverity(severity)
                .setLogName(logName)
                .build();

        logging.write(Collections.singletonList(entry));
        logging.flush();
        log.info("write log to cloud monitoring: {}, level: {}", message, severity.name());
    }

    @PreDestroy
    public void close() throws Exception {
        logging.close();
    }
}
