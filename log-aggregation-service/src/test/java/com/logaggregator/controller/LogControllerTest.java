package com.logaggregator.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logaggregator.dto.*;
import com.logaggregator.model.LogEntry;
import com.logaggregator.model.LogLevel;
import com.logaggregator.service.LogService;
import com.logaggregator.service.LogSseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LogController.class)
class LogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LogService logService;

    @MockBean
    private LogSseService logSseService;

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
    void ingestLog_Success() throws Exception {
        when(logService.ingestLog(any(LogIngestRequest.class))).thenReturn(testLogEntry);

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testIngestRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.serviceName").value("test-service"))
                .andExpect(jsonPath("$.data.logLevel").value("INFO"))
                .andExpect(jsonPath("$.data.message").value("Test message"));

        verify(logService).ingestLog(any(LogIngestRequest.class));
    }

    @Test
    void ingestLog_InvalidRequest_MissingServiceName() throws Exception {
        LogIngestRequest invalidRequest = LogIngestRequest.builder()
                .logLevel(LogLevel.INFO)
                .message("Test message")
                .build();

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void ingestLog_InvalidRequest_EmptyMessage() throws Exception {
        LogIngestRequest invalidRequest = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel(LogLevel.INFO)
                .message("")
                .build();

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void ingestLog_InvalidRequest_NullLogLevel() throws Exception {
        LogIngestRequest invalidRequest = LogIngestRequest.builder()
                .serviceName("test-service")
                .message("Test message")
                .build();

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void ingestLogsBulk_Success() throws Exception {
        List<LogEntry> savedEntries = Arrays.asList(testLogEntry, 
                LogEntry.builder().id(2L).serviceName("test-service").logLevel(LogLevel.ERROR).message("Error message").timestamp(LocalDateTime.now()).build());
        
        when(logService.ingestLogs(any(BulkLogIngestRequest.class))).thenReturn(savedEntries);

        BulkLogIngestRequest bulkRequest = BulkLogIngestRequest.builder()
                .logs(Arrays.asList(
                        testIngestRequest,
                        LogIngestRequest.builder().serviceName("test-service").logLevel(LogLevel.ERROR).message("Error message").build()
                ))
                .build();

        mockMvc.perform(post("/api/v1/logs/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bulkRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data", hasSize(2)));

        verify(logService).ingestLogs(any(BulkLogIngestRequest.class));
    }

    @Test
    void ingestLogsBulk_EmptyList() throws Exception {
        BulkLogIngestRequest emptyRequest = BulkLogIngestRequest.builder()
                .logs(Collections.emptyList())
                .build();

        mockMvc.perform(post("/api/v1/logs/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void queryLogs_WithAllFilters() throws Exception {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logService.queryLogs(any(LogQueryParams.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/logs")
                        .param("serviceName", "test-service")
                        .param("level", "INFO")
                        .param("startTime", "2024-01-01T00:00:00")
                        .param("endTime", "2024-12-31T23:59:59")
                        .param("lastMinutes", "60")
                        .param("keyword", "test")
                        .param("page", "0")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());

        verify(logService).queryLogs(any(LogQueryParams.class));
    }

    @Test
    void queryLogs_NoFilters() throws Exception {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logService.queryLogs(any(LogQueryParams.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void getLogsByService_Success() throws Exception {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logService.getLogsByService("test-service", 0, 50)).thenReturn(page);

        mockMvc.perform(get("/api/v1/logs/service/test-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].serviceName").value("test-service"));
    }

    @Test
    void getLogsByLevel_Success() throws Exception {
        Page<LogEntry> page = new PageImpl<>(Collections.singletonList(testLogEntry));
        when(logService.getLogsByLevel(LogLevel.ERROR, 0, 50)).thenReturn(page);

        mockMvc.perform(get("/api/v1/logs/level/ERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getLogsByLevel_InvalidLevel() throws Exception {
        // Invalid enum value results in 500 due to Spring's type conversion failure
        mockMvc.perform(get("/api/v1/logs/level/INVALID_LEVEL"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void getRecentLogs_Success() throws Exception {
        when(logService.getRecentLogs(60)).thenReturn(Collections.singletonList(testLogEntry));

        mockMvc.perform(get("/api/v1/logs/recent")
                        .param("minutes", "60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void getRecentLogs_DefaultMinutes() throws Exception {
        when(logService.getRecentLogs(60)).thenReturn(Collections.singletonList(testLogEntry));

        mockMvc.perform(get("/api/v1/logs/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(logService).getRecentLogs(60);
    }

    @Test
    void getServiceNames_Success() throws Exception {
        when(logService.getServiceNames()).thenReturn(Arrays.asList("service-1", "service-2"));

        mockMvc.perform(get("/api/v1/logs/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0]").value("service-1"));
    }

    @Test
    void getServiceNames_Empty() throws Exception {
        when(logService.getServiceNames()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/logs/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void getLogCount_Success() throws Exception {
        when(logService.getLogCount()).thenReturn(100L);

        mockMvc.perform(get("/api/v1/logs/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(100));
    }

    @Test
    void streamLogs_Success() throws Exception {
        org.springframework.web.servlet.mvc.method.annotation.SseEmitter emitter = 
                new org.springframework.web.servlet.mvc.method.annotation.SseEmitter();
        when(logSseService.subscribe()).thenReturn(emitter);

        mockMvc.perform(get("/api/v1/logs/stream")
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk());

        verify(logSseService).subscribe();
    }

    @Test
    void ingestLog_MessageTooLong() throws Exception {
        String longMessage = "a".repeat(4001);
        LogIngestRequest invalidRequest = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel(LogLevel.INFO)
                .message(longMessage)
                .build();

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void ingestLog_ServiceNameTooLong() throws Exception {
        String longName = "a".repeat(101);
        LogIngestRequest invalidRequest = LogIngestRequest.builder()
                .serviceName(longName)
                .logLevel(LogLevel.INFO)
                .message("Test message")
                .build();

        mockMvc.perform(post("/api/v1/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
