package com.logaggregator.collector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the Log Collector Service.
 * This service monitors log files on disk and sends them to the aggregation service.
 */
@SpringBootApplication
@EnableScheduling
public class LogCollectorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogCollectorServiceApplication.class, args);
    }
}
