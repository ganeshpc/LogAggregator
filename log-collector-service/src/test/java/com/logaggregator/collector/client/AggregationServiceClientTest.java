package com.logaggregator.collector.client;

import com.logaggregator.collector.config.AggregationServiceProperties;
import com.logaggregator.collector.dto.LogIngestRequest;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AggregationServiceClientTest {

    private MockWebServer mockWebServer;
    private AggregationServiceClient client;
    private AggregationServiceProperties properties;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        properties = new AggregationServiceProperties();
        properties.setUrl(mockWebServer.url("/api/v1/logs").toString());
        properties.setBatchSize(100);
        properties.setTimeoutSeconds(30);

        client = new AggregationServiceClient(properties);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void sendLog_Success() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"success\": true, \"data\": {\"id\": 1}}"));

        LogIngestRequest request = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel("INFO")
                .message("Test message")
                .timestamp(LocalDateTime.now())
                .build();

        boolean result = client.sendLog(request);

        assertThat(result).isTrue();
        
        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        assertThat(recordedRequest.getMethod()).isEqualTo("POST");
        assertThat(recordedRequest.getPath()).isEqualTo("/api/v1/logs");
    }

    @Test
    void sendLog_ServerError() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error"));

        LogIngestRequest request = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel("INFO")
                .message("Test message")
                .build();

        boolean result = client.sendLog(request);

        assertThat(result).isFalse();
    }

    @Test
    void sendLog_BadRequest() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(400)
                .setBody("Bad Request"));

        LogIngestRequest request = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel("INFO")
                .message("Test message")
                .build();

        boolean result = client.sendLog(request);

        assertThat(result).isFalse();
    }

    @Test
    void sendLog_ConnectionError() {
        // Shutdown server to simulate connection error
        try {
            mockWebServer.shutdown();
        } catch (IOException ignored) {}

        LogIngestRequest request = LogIngestRequest.builder()
                .serviceName("test-service")
                .logLevel("INFO")
                .message("Test message")
                .build();

        boolean result = client.sendLog(request);

        assertThat(result).isFalse();
    }

    @Test
    void sendLogsBatch_Success() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"success\": true, \"data\": [{\"id\": 1}, {\"id\": 2}]}"));

        List<LogIngestRequest> requests = Arrays.asList(
                LogIngestRequest.builder()
                        .serviceName("test-service")
                        .logLevel("INFO")
                        .message("Message 1")
                        .build(),
                LogIngestRequest.builder()
                        .serviceName("test-service")
                        .logLevel("ERROR")
                        .message("Message 2")
                        .build()
        );

        int result = client.sendLogsBatch(requests);

        assertThat(result).isEqualTo(2);
        
        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        assertThat(recordedRequest.getMethod()).isEqualTo("POST");
        assertThat(recordedRequest.getPath()).isEqualTo("/api/v1/logs/bulk");
    }

    @Test
    void sendLogsBatch_EmptyList() {
        int result = client.sendLogsBatch(Collections.emptyList());

        assertThat(result).isEqualTo(0);
    }

    @Test
    void sendLogsBatch_ServerError() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error"));

        List<LogIngestRequest> requests = Arrays.asList(
                LogIngestRequest.builder()
                        .serviceName("test-service")
                        .logLevel("INFO")
                        .message("Message 1")
                        .build()
        );

        int result = client.sendLogsBatch(requests);

        assertThat(result).isEqualTo(0);
    }

    @Test
    void sendLogsBatch_PartialFailure() throws InterruptedException {
        // First request fails
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500));
        
        // Second request succeeds
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
                .setBody("{\"success\": true}"));

        List<LogIngestRequest> requests = Arrays.asList(
                LogIngestRequest.builder()
                        .serviceName("test-service")
                        .logLevel("INFO")
                        .message("Message 1")
                        .build()
        );

        int result = client.sendLogsBatch(requests);

        // Should return 0 for failed batch
        assertThat(result).isEqualTo(0);
    }

    @Test
    void sendLogsBatch_LargeBatch() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
                .setBody("{\"success\": true}"));

        // Create a batch of 100 logs
        List<LogIngestRequest> requests = new java.util.ArrayList<>();
        for (int i = 0; i < 100; i++) {
            requests.add(LogIngestRequest.builder()
                    .serviceName("test-service")
                    .logLevel("INFO")
                    .message("Message " + i)
                    .build());
        }

        int result = client.sendLogsBatch(requests);

        assertThat(result).isEqualTo(100);
    }

    @Test
    void sendLog_RequestBodyContainsCorrectData() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(201)
                .setBody("{\"success\": true}"));

        LogIngestRequest request = LogIngestRequest.builder()
                .serviceName("my-service")
                .logLevel("ERROR")
                .message("Critical error occurred")
                .sourceFile("ErrorHandler.java")
                .lineNumber(42)
                .threadName("worker-1")
                .timestamp(LocalDateTime.of(2024, 1, 15, 10, 30, 0))
                .build();

        client.sendLog(request);

        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        String body = recordedRequest.getBody().readUtf8();
        
        assertThat(body).contains("\"serviceName\":\"my-service\"");
        assertThat(body).contains("\"logLevel\":\"ERROR\"");
        assertThat(body).contains("\"message\":\"Critical error occurred\"");
        assertThat(body).contains("\"sourceFile\":\"ErrorHandler.java\"");
        assertThat(body).contains("\"lineNumber\":42");
        assertThat(body).contains("\"threadName\":\"worker-1\"");
    }
}
