package com.logaggregator.service;

import com.logaggregator.dto.LogEntryResponse;
import com.logaggregator.model.LogEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Service for managing Server-Sent Events (SSE) connections.
 * Allows clients to subscribe to real-time log updates.
 */
@Service
@Slf4j
public class LogSseService {

    // Thread-safe set of active SSE emitters
    private final Set<SseEmitter> emitters = new CopyOnWriteArraySet<>();

    // Default timeout: 10 minutes
    private static final long DEFAULT_TIMEOUT = 10 * 60 * 1000L;

    /**
     * Create and register a new SSE emitter for a client.
     */
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(DEFAULT_TIMEOUT);
        
        // Add to active emitters
        emitters.add(emitter);
        log.info("New SSE client connected. Total clients: {}", emitters.size());

        // Handle completion (client disconnect)
        emitter.onCompletion(() -> {
            emitters.remove(emitter);
            log.debug("SSE client disconnected (completion). Total clients: {}", emitters.size());
        });

        // Handle timeout
        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            log.debug("SSE client disconnected (timeout). Total clients: {}", emitters.size());
        });

        // Handle error
        emitter.onError((e) -> {
            emitters.remove(emitter);
            log.debug("SSE client disconnected (error). Total clients: {}", emitters.size());
        });

        // Send initial connection confirmation
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"message\": \"Connected to log stream\"}"));
        } catch (IOException e) {
            emitters.remove(emitter);
            log.warn("Failed to send initial message to SSE client");
        }

        return emitter;
    }

    /**
     * Broadcast a log entry to all connected clients.
     */
    public void broadcastLog(LogEntry logEntry) {
        if (emitters.isEmpty()) {
            return;
        }

        LogEntryResponse response = LogEntryResponse.builder()
                .id(logEntry.getId())
                .serviceName(logEntry.getServiceName())
                .logLevel(logEntry.getLogLevel())
                .message(logEntry.getMessage())
                .timestamp(logEntry.getTimestamp())
                .sourceFile(logEntry.getSourceFile())
                .lineNumber(logEntry.getLineNumber())
                .threadName(logEntry.getThreadName())
                .ingestedAt(logEntry.getIngestedAt())
                .build();

        // Create the SSE event
        SseEmitter.SseEventBuilder event = SseEmitter.event()
                .name("log")
                .data(response);

        // Broadcast to all emitters, removing dead ones
        emitters.forEach(emitter -> {
            try {
                emitter.send(event);
            } catch (IOException e) {
                emitters.remove(emitter);
                log.debug("Removed dead SSE emitter during broadcast");
            }
        });
    }

    /**
     * Broadcast multiple log entries (batch).
     */
    public void broadcastLogs(List<LogEntry> logEntries) {
        logEntries.forEach(this::broadcastLog);
    }

    /**
     * Get current number of connected clients.
     */
    public int getSubscriberCount() {
        return emitters.size();
    }

    /**
     * Close all connections (for shutdown).
     */
    public void closeAll() {
        emitters.forEach(emitter -> {
            try {
                emitter.complete();
            } catch (Exception ignored) {
            }
        });
        emitters.clear();
        log.info("All SSE connections closed");
    }
}
