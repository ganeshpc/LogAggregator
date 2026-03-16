package com.logaggregator.collector.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO matching the log aggregation service's ingest request format.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogIngestRequest {

    @JsonProperty("serviceName")
    private String serviceName;

    @JsonProperty("logLevel")
    private String logLevel;

    @JsonProperty("message")
    private String message;

    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    @JsonProperty("sourceFile")
    private String sourceFile;

    @JsonProperty("lineNumber")
    private Integer lineNumber;

    @JsonProperty("threadName")
    private String threadName;
}
