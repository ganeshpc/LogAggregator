package com.logaggregator.dto;

import com.logaggregator.model.LogLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for log query parameters.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogQueryParams {

    private String serviceName;
    private LogLevel logLevel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer lastMinutes;
    private String keyword;
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int size = 100;
}
