package com.logaggregator.mapper;

import com.logaggregator.dto.LogEntryResponse;
import com.logaggregator.dto.LogIngestRequest;
import com.logaggregator.model.LogEntry;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper for converting between LogEntry entity and DTOs.
 */
@Component
public class LogMapper {

    public LogEntry toEntity(LogIngestRequest request) {
        return LogEntry.builder()
                .serviceName(request.getServiceName())
                .logLevel(request.getLogLevel())
                .message(request.getMessage())
                .timestamp(request.getTimestamp())
                .sourceFile(request.getSourceFile())
                .lineNumber(request.getLineNumber())
                .threadName(request.getThreadName())
                .build();
    }

    public LogEntryResponse toResponse(LogEntry entity) {
        return LogEntryResponse.builder()
                .id(entity.getId())
                .serviceName(entity.getServiceName())
                .logLevel(entity.getLogLevel())
                .message(entity.getMessage())
                .timestamp(entity.getTimestamp())
                .sourceFile(entity.getSourceFile())
                .lineNumber(entity.getLineNumber())
                .threadName(entity.getThreadName())
                .ingestedAt(entity.getIngestedAt())
                .build();
    }

    public List<LogEntry> toEntityList(List<LogIngestRequest> requests) {
        return requests.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
    }

    public List<LogEntryResponse> toResponseList(List<LogEntry> entities) {
        return entities.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }
}
