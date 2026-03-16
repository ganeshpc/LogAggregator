package com.logaggregator.dto;

import com.logaggregator.model.LogLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for log entry response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogEntryResponse {

    private Long id;
    private String serviceName;
    private LogLevel logLevel;
    private String message;
    private LocalDateTime timestamp;
    private String sourceFile;
    private Integer lineNumber;
    private String threadName;
    private LocalDateTime ingestedAt;
}
