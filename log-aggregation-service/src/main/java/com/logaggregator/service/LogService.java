package com.logaggregator.service;

import com.logaggregator.dto.BulkLogIngestRequest;
import com.logaggregator.dto.LogIngestRequest;
import com.logaggregator.dto.LogQueryParams;
import com.logaggregator.mapper.LogMapper;
import com.logaggregator.model.LogEntry;
import com.logaggregator.model.LogLevel;
import com.logaggregator.repository.LogEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service layer for log operations.
 * Handles business logic for log ingestion and querying.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class LogService {

    private final LogEntryRepository logEntryRepository;
    private final LogMapper logMapper;
    private final LogSseService logSseService;

    /**
     * Ingest a single log entry. Timestamp is auto-added if not provided.
     */
    public LogEntry ingestLog(LogIngestRequest request) {
        LogEntry entry = logMapper.toEntity(request);
        // Timestamp is auto-set by entity @PrePersist if null
        LogEntry saved = logEntryRepository.save(entry);
        log.debug("Ingested log from service: {}, level: {}", saved.getServiceName(), saved.getLogLevel());
        
        // Broadcast to SSE subscribers
        logSseService.broadcastLog(saved);
        
        return saved;
    }

    /**
     * Ingest multiple log entries in bulk.
     */
    public List<LogEntry> ingestLogs(BulkLogIngestRequest request) {
        List<LogEntry> entries = logMapper.toEntityList(request.getLogs());
        List<LogEntry> saved = logEntryRepository.saveAll(entries);
        log.info("Bulk ingested {} logs", saved.size());
        
        // Broadcast to SSE subscribers
        logSseService.broadcastLogs(saved);
        
        return saved;
    }

    /**
     * Query logs with various filters.
     */
    @Transactional(readOnly = true)
    public Page<LogEntry> queryLogs(LogQueryParams params) {
        Pageable pageable = PageRequest.of(
                params.getPage(),
                Math.min(params.getSize(), 1000),
                Sort.by(Sort.Direction.DESC, "timestamp")
        );

        // Handle lastMinutes parameter
        LocalDateTime startTime = params.getStartTime();
        LocalDateTime endTime = params.getEndTime();
        
        if (params.getLastMinutes() != null && params.getLastMinutes() > 0) {
            endTime = LocalDateTime.now();
            startTime = endTime.minusMinutes(params.getLastMinutes());
        }

        return logEntryRepository.findByFilters(
                params.getServiceName(),
                params.getLogLevel(),
                startTime,
                endTime,
                params.getKeyword(),
                pageable
        );
    }

    /**
     * Get logs by service name.
     */
    @Transactional(readOnly = true)
    public Page<LogEntry> getLogsByService(String serviceName, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 1000), 
                Sort.by(Sort.Direction.DESC, "timestamp"));
        return logEntryRepository.findByServiceName(serviceName, pageable);
    }

    /**
     * Get logs by log level.
     */
    @Transactional(readOnly = true)
    public Page<LogEntry> getLogsByLevel(LogLevel logLevel, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 1000), 
                Sort.by(Sort.Direction.DESC, "timestamp"));
        return logEntryRepository.findByLogLevel(logLevel, pageable);
    }

    /**
     * Get recent logs from last X minutes.
     */
    @Transactional(readOnly = true)
    public List<LogEntry> getRecentLogs(int minutes) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(minutes);
        Pageable pageable = PageRequest.of(0, 1000, Sort.by(Sort.Direction.DESC, "timestamp"));
        return logEntryRepository.findRecentLogs(since, pageable);
    }

    /**
     * Get distinct service names.
     */
    @Transactional(readOnly = true)
    public List<String> getServiceNames() {
        return logEntryRepository.findDistinctServiceNames();
    }

    /**
     * Get log count statistics.
     */
    @Transactional(readOnly = true)
    public long getLogCount() {
        return logEntryRepository.count();
    }
}
