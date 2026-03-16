package com.logaggregator.collector.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Configuration properties for the log collector.
 */
@Component
@ConfigurationProperties(prefix = "collector")
@Data
public class CollectorProperties {

    private int pollIntervalSeconds = 10;
    private int maxFilesPerScan = 50;
    private int tailLines = 1000;
    private List<LogSourceConfig> logSources;

    @Data
    public static class LogSourceConfig {
        private String name;
        private String path;
        private String pattern = "*.log";
    }
}
