package com.logaggregator.collector.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for bulk log ingest request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkLogIngestRequest {

    @JsonProperty("logs")
    private List<LogIngestRequest> logs;
}
