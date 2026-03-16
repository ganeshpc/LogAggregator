package com.logaggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Log Aggregation Service.
 * This service provides REST APIs for ingesting and querying logs
 * from multiple distributed services.
 */
@SpringBootApplication
public class LogAggregationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogAggregationServiceApplication.class, args);
    }
}
