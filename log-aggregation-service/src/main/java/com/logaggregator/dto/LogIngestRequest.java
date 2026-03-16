package com.logaggregator.dto;

import com.logaggregator.model.LogLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for ingesting a single log entry.
 * The timestamp is optional - if not provided, it will be auto-generated.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogIngestRequest {

    @NotBlank(message = "Service name is required")
    @Size(max = 100, message = "Service name must not exceed 100 characters")
    private String serviceName;

    @NotNull(message = "Log level is required")
    private LogLevel logLevel;

    @NotBlank(message = "Message is required")
    @Size(max = 4000, message = "Message must not exceed 4000 characters")
    private String message;

    private LocalDateTime timestamp;

    @Size(max = 255, message = "Source file must not exceed 255 characters")
    private String sourceFile;

    private Integer lineNumber;

    @Size(max = 100, message = "Thread name must not exceed 100 characters")
    private String threadName;
}
