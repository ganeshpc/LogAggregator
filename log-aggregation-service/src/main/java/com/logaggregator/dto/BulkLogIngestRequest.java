package com.logaggregator.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for ingesting multiple log entries in a single request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkLogIngestRequest {

    @NotEmpty(message = "Logs list cannot be empty")
    @Valid
    private List<LogIngestRequest> logs;
}
