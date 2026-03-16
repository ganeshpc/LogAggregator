package com.logaggregator.collector.client;

import com.logaggregator.collector.config.AggregationServiceProperties;
import com.logaggregator.collector.dto.BulkLogIngestRequest;
import com.logaggregator.collector.dto.LogIngestRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;

/**
 * Client for sending logs to the log aggregation service.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AggregationServiceClient {

    private final AggregationServiceProperties properties;
    private volatile WebClient webClient;

    private WebClient getWebClient() {
        if (webClient == null) {
            webClient = WebClient.builder()
                    .baseUrl(properties.getUrl())
                    .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                    .build();
        }
        return webClient;
    }

    public boolean sendLog(LogIngestRequest request) {
        try {
            getWebClient().post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .toBodilessEntity()
                    .block();
            return true;
        } catch (WebClientResponseException e) {
            log.error("Failed to send log to aggregation service: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return false;
        } catch (Exception e) {
            log.error("Error sending log to aggregation service: {}", e.getMessage());
            return false;
        }
    }

    public int sendLogsBatch(List<LogIngestRequest> requests) {
        if (requests.isEmpty()) {
            return 0;
        }

        try {
            BulkLogIngestRequest bulkRequest = BulkLogIngestRequest.builder()
                    .logs(requests)
                    .build();

            getWebClient().post()
                    .uri("/bulk")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(bulkRequest)
                    .retrieve()
                    .toBodilessEntity()
                    .block();

            return requests.size();
        } catch (WebClientResponseException e) {
            log.error("Failed to send batch to aggregation service: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return 0;
        } catch (Exception e) {
            log.error("Error sending batch to aggregation service: {}", e.getMessage());
            return 0;
        }
    }
}
