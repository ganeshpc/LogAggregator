package com.logaggregator.controller;

import com.logaggregator.dto.*;
import com.logaggregator.model.LogEntry;
import com.logaggregator.model.LogLevel;
import com.logaggregator.service.LogService;
import com.logaggregator.service.LogSseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for log ingestion and querying operations.
 */
@RestController
@RequestMapping("/api/v1/logs")
@RequiredArgsConstructor
@Slf4j
public class LogController {

    private final LogService logService;
    private final LogSseService logSseService;

    /**
     * Ingest a single log entry.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<LogEntryResponse>> ingestLog(
            @Valid @RequestBody LogIngestRequest request) {
        log.debug("Received log ingest request from service: {}", request.getServiceName());
        LogEntry saved = logService.ingestLog(request);
        LogEntryResponse response = mapToResponse(saved);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Log ingested successfully", response));
    }

    /**
     * Ingest multiple log entries in bulk.
     */
    @PostMapping("/bulk")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> ingestLogs(
            @Valid @RequestBody BulkLogIngestRequest request) {
        log.debug("Received bulk log ingest request with {} logs", request.getLogs().size());
        List<LogEntry> saved = logService.ingestLogs(request);
        List<LogEntryResponse> responses = saved.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(String.format("%d logs ingested successfully", responses.size()), responses));
    }

    /**
     * Query logs with multiple filter options.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<LogEntryResponse>>> queryLogs(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) LogLevel level,
            @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) Integer lastMinutes,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        
        LogQueryParams params = LogQueryParams.builder()
                .serviceName(serviceName)
                .logLevel(level)
                .startTime(startTime)
                .endTime(endTime)
                .lastMinutes(lastMinutes)
                .keyword(keyword)
                .page(page)
                .size(size)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);
        PageResponse<LogEntryResponse> pageResponse = PageResponse.<LogEntryResponse>builder()
                .content(result.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.success(pageResponse));
    }

    /**
     * Get logs by service name.
     */
    @GetMapping("/service/{serviceName}")
    public ResponseEntity<ApiResponse<PageResponse<LogEntryResponse>>> getLogsByService(
            @PathVariable String serviceName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        
        Page<LogEntry> result = logService.getLogsByService(serviceName, page, size);
        PageResponse<LogEntryResponse> pageResponse = buildPageResponse(result);
        return ResponseEntity.ok(ApiResponse.success(pageResponse));
    }

    /**
     * Get logs by log level.
     */
    @GetMapping("/level/{level}")
    public ResponseEntity<ApiResponse<PageResponse<LogEntryResponse>>> getLogsByLevel(
            @PathVariable LogLevel level,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        
        Page<LogEntry> result = logService.getLogsByLevel(level, page, size);
        PageResponse<LogEntryResponse> pageResponse = buildPageResponse(result);
        return ResponseEntity.ok(ApiResponse.success(pageResponse));
    }

    /**
     * Get recent logs from last X minutes.
     */
    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getRecentLogs(
            @RequestParam(defaultValue = "60") int minutes) {
        
        List<LogEntry> result = logService.getRecentLogs(minutes);
        List<LogEntryResponse> responses = result.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    /**
     * Get list of registered service names.
     */
    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<String>>> getServiceNames() {
        List<String> services = logService.getServiceNames();
        return ResponseEntity.ok(ApiResponse.success(services));
    }

    /**
     * Get total log count.
     */
    @GetMapping("/count")
    public ResponseEntity<ApiResponse<Long>> getLogCount() {
        long count = logService.getLogCount();
        return ResponseEntity.ok(ApiResponse.success("Total log count", count));
    }

    /**
     * Subscribe to real-time log stream via Server-Sent Events.
     * Clients will receive log entries as they are ingested.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs() {
        log.info("New SSE client connecting");
        return logSseService.subscribe();
    }

    // Helper methods
    private LogEntryResponse mapToResponse(LogEntry entry) {
        return LogEntryResponse.builder()
                .id(entry.getId())
                .serviceName(entry.getServiceName())
                .logLevel(entry.getLogLevel())
                .message(entry.getMessage())
                .timestamp(entry.getTimestamp())
                .sourceFile(entry.getSourceFile())
                .lineNumber(entry.getLineNumber())
                .threadName(entry.getThreadName())
                .ingestedAt(entry.getIngestedAt())
                .build();
    }

    private PageResponse<LogEntryResponse> buildPageResponse(Page<LogEntry> result) {
        return PageResponse.<LogEntryResponse>builder()
                .content(result.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()))
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }
}
