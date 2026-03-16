package com.logaggregator.service;

import com.logaggregator.dto.BulkLogIngestRequest;
import com.logaggregator.dto.LogIngestRequest;
import com.logaggregator.dto.LogQueryParams;
import com.logaggregator.mapper.LogMapper;
import com.logaggregator.model.LogEntry;
import com.logaggregator.model.LogLevel;
import com.logaggregator.repository.LogEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {

    @Mock
    private LogEntryRepository logEntryRepository;

    @Mock
    private LogMapper logMapper;

    @Mock
    private LogSseService logSseService;

    @InjectMocks
    private LogService logService;

    private LogEntry testLogEntry;
    private LogIngestRequest testIngestRequest;

    @BeforeEach
    void setUp() {
        testLogEntry = LogEntry.builder()
                .id(1L)
                .serviceName("test-service")
                .logLevel(LogLevel.INFO)
                .message("Test message")
                .timestamp(LocalDateTime.now())
                .ingestedAt(LocalDateTime.now())
                .build();

        testIngestRequest = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel(LogLevel.INFO)
                .message("Test message")
                .build();
    }

    @Test
    void ingestLog_Success() {
        when(logMapper.toEntity(any(LogIngestRequest.class))).thenReturn(testLogEntry);
        when(logEntryRepository.save(any(LogEntry.class))).thenReturn(testLogEntry);

        LogEntry result = logService.ingestLog(testIngestRequest);

        assertThat(result).isNotNull();
        assertThat(result.getServiceName()).isEqualTo("test-service");
        assertThat(result.getLogLevel()).isEqualTo(LogLevel.INFO);
        verify(logEntryRepository).save(any(LogEntry.class));
        verify(logSseService).broadcastLog(testLogEntry);
    }

    @Test
    void ingestLog_WithTimestamp() {
        LocalDateTime customTimestamp = LocalDateTime.of(2024, 1, 1, 10, 0, 0);
        testIngestRequest.setTimestamp(customTimestamp);
        
        when(logMapper.toEntity(any(LogIngestRequest.class))).thenReturn(testLogEntry);
        when(logEntryRepository.save(any(LogEntry.class))).thenReturn(testLogEntry);

        LogEntry result = logService.ingestLog(testIngestRequest);

        assertThat(result).isNotNull();
        verify(logSseService).broadcastLog(testLogEntry);
    }

    @Test
    void ingestLogsBulk_Success() {
        LogIngestRequest request2 = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel(LogLevel.ERROR)
                .message("Error message")
                .build();

        LogEntry entry2 = LogEntry.builder()
                .id(2L)
                .serviceName("test-service")
                .logLevel(LogLevel.ERROR)
                .message("Error message")
                .timestamp(LocalDateTime.now())
                .build();

        List<LogEntry> entries = Arrays.asList(testLogEntry, entry2);
        BulkLogIngestRequest bulkRequest = BulkLogIngestRequest.builder()
                .logs(Arrays.asList(testIngestRequest, request2))
                .build();

        when(logMapper.toEntityList(anyList())).thenReturn(entries);
        when(logEntryRepository.saveAll(anyList())).thenReturn(entries);

        List<LogEntry> result = logService.ingestLogs(bulkRequest);

        assertThat(result).hasSize(2);
        verify(logEntryRepository).saveAll(anyList());
        verify(logSseService).broadcastLogs(entries);
    }

    @Test
    void ingestLogsBulk_EmptyList() {
        BulkLogIngestRequest bulkRequest = BulkLogIngestRequest.builder()
                .logs(Collections.emptyList())
                .build();

        when(logMapper.toEntityList(anyList())).thenReturn(Collections.emptyList());
        when(logEntryRepository.saveAll(anyList())).thenReturn(Collections.emptyList());

        List<LogEntry> result = logService.ingestLogs(bulkRequest);

        assertThat(result).isEmpty();
        verify(logSseService).broadcastLogs(Collections.emptyList());
    }

    @Test
    void queryLogs_WithServiceName() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LogQueryParams params = LogQueryParams.builder()
                .serviceName("test-service")
                .page(0)
                .size(50)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);

        assertThat(result.getContent()).hasSize(1);
        verify(logEntryRepository).findByFilters(eq("test-service"), isNull(), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void queryLogs_WithLogLevel() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LogQueryParams params = LogQueryParams.builder()
                .logLevel(LogLevel.ERROR)
                .page(0)
                .size(50)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);

        verify(logEntryRepository).findByFilters(isNull(), eq(LogLevel.ERROR), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void queryLogs_WithLastMinutes() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LogQueryParams params = LogQueryParams.builder()
                .lastMinutes(30)
                .page(0)
                .size(50)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);

        verify(logEntryRepository).findByFilters(isNull(), isNull(), any(LocalDateTime.class), any(LocalDateTime.class), isNull(), any(Pageable.class));
    }

    @Test
    void queryLogs_WithKeyword() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LogQueryParams params = LogQueryParams.builder()
                .keyword("error")
                .page(0)
                .size(50)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);

        verify(logEntryRepository).findByFilters(isNull(), isNull(), isNull(), isNull(), eq("error"), any(Pageable.class));
    }

    @Test
    void queryLogs_WithTimeRange() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2024, 1, 31, 23, 59);

        LogQueryParams params = LogQueryParams.builder()
                .startTime(start)
                .endTime(end)
                .page(0)
                .size(50)
                .build();

        Page<LogEntry> result = logService.queryLogs(params);

        verify(logEntryRepository).findByFilters(isNull(), isNull(), eq(start), eq(end), isNull(), any(Pageable.class));
    }

    @Test
    void queryLogs_SizeLimitEnforced() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByFilters(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        LogQueryParams params = LogQueryParams.builder()
                .page(0)
                .size(5000)  // Requesting more than allowed
                .build();

        logService.queryLogs(params);

        verify(logEntryRepository).findByFilters(any(), any(), any(), any(), any(), argThat((Pageable p) -> p.getPageSize() <= 1000));
    }

    @Test
    void getLogsByService_Success() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByServiceName(eq("test-service"), any(Pageable.class)))
                .thenReturn(page);

        Page<LogEntry> result = logService.getLogsByService("test-service", 0, 50);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getServiceName()).isEqualTo("test-service");
    }

    @Test
    void getLogsByLevel_Success() {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logEntryRepository.findByLogLevel(eq(LogLevel.ERROR), any(Pageable.class)))
                .thenReturn(page);

        Page<LogEntry> result = logService.getLogsByLevel(LogLevel.ERROR, 0, 50);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getRecentLogs_Success() {
        List<LogEntry> logs = Arrays.asList(
                LogEntry.builder().id(1L).serviceName("svc").logLevel(LogLevel.INFO).message("msg1").timestamp(LocalDateTime.now()).build(),
                LogEntry.builder().id(2L).serviceName("svc").logLevel(LogLevel.ERROR).message("msg2").timestamp(LocalDateTime.now().minusMinutes(30)).build()
        );
        
        when(logEntryRepository.findRecentLogs(any(LocalDateTime.class), any(Pageable.class)))
                .thenReturn(logs);

        List<LogEntry> result = logService.getRecentLogs(60);

        assertThat(result).hasSize(2);
        verify(logEntryRepository).findRecentLogs(any(LocalDateTime.class), any(Pageable.class));
    }

    @Test
    void getServiceNames_Success() {
        List<String> services = Arrays.asList("service-1", "service-2", "service-3");
        when(logEntryRepository.findDistinctServiceNames()).thenReturn(services);

        List<String> result = logService.getServiceNames();

        assertThat(result).hasSize(3);
        assertThat(result).containsExactly("service-1", "service-2", "service-3");
    }

    @Test
    void getServiceNames_Empty() {
        when(logEntryRepository.findDistinctServiceNames()).thenReturn(Collections.emptyList());

        List<String> result = logService.getServiceNames();

        assertThat(result).isEmpty();
    }

    @Test
    void getLogCount_Success() {
        when(logEntryRepository.count()).thenReturn(1000L);

        long result = logService.getLogCount();

        assertThat(result).isEqualTo(1000L);
    }

    @Test
    void getLogCount_Zero() {
        when(logEntryRepository.count()).thenReturn(0L);

        long result = logService.getLogCount();

        assertThat(result).isEqualTo(0L);
    }
}
