package com.logaggregator.collector.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for the log aggregation service client.
 */
@Component
@ConfigurationProperties(prefix = "log.aggregation.service")
@Data
public class AggregationServiceProperties {

    private String url = "http://localhost:8080/api/v1/logs";
    private int batchSize = 100;
    private int timeoutSeconds = 30;
}
