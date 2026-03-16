package com.logaggregator.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity representing a log entry in the system.
 * Each log entry contains metadata about the source service,
 * log level, message, and timestamps.
 */
@Entity
@Table(name = "log_entries", indexes = {
    @Index(name = "idx_service_name", columnList = "serviceName"),
    @Index(name = "idx_log_level", columnList = "logLevel"),
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_service_level", columnList = "serviceName, logLevel")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service_name", nullable = false, length = 100)
    private String serviceName;

    @Column(name = "log_level", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private LogLevel logLevel;

    @Column(name = "message", nullable = false, length = 4000)
    private String message;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "source_file", length = 255)
    private String sourceFile;

    @Column(name = "line_number")
    private Integer lineNumber;

    @Column(name = "thread_name", length = 100)
    private String threadName;

    @Column(name = "ingested_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime ingestedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        if (ingestedAt == null) {
            ingestedAt = LocalDateTime.now();
        }
    }
}
