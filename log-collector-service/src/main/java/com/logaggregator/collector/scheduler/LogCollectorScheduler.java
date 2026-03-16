package com.logaggregator.collector.scheduler;

import com.logaggregator.collector.client.AggregationServiceClient;
import com.logaggregator.collector.config.CollectorProperties;
import com.logaggregator.collector.dto.LogIngestRequest;
import com.logaggregator.collector.parser.LogParser;
import com.logaggregator.collector.service.FileReaderService;
import com.logaggregator.collector.service.FileReaderService.LogFileInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Scheduled task that periodically scans log directories and sends logs to the aggregation service.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LogCollectorScheduler {

    private final FileReaderService fileReaderService;
    private final LogParser logParser;
    private final AggregationServiceClient aggregationServiceClient;
    private final CollectorProperties collectorProperties;

    @Scheduled(fixedRateString = "${collector.poll-interval-seconds:10}000")
    public void collectLogs() {
        log.debug("Starting log collection cycle");

        List<LogFileInfo> logFiles = fileReaderService.discoverLogFiles();
        if (logFiles.isEmpty()) {
            log.debug("No log files found to process");
            return;
        }

        List<LogIngestRequest> allLogs = new ArrayList<>();
        int processedFiles = 0;

        for (LogFileInfo fileInfo : logFiles) {
            if (processedFiles >= collectorProperties.getMaxFilesPerScan()) {
                break;
            }

            try {
                List<String> lines = fileReaderService.readLastLines(
                        fileInfo.getPath(),
                        collectorProperties.getTailLines()
                );

                if (!lines.isEmpty()) {
                    List<LogIngestRequest> requests = logParser.parseLines(fileInfo.getServiceName(), lines);
                    allLogs.addAll(requests);
                    log.debug("Parsed {} lines from {} for service {}", 
                            requests.size(), fileInfo.getPath().getFileName(), fileInfo.getServiceName());
                }
                processedFiles++;
            } catch (Exception e) {
                log.error("Error processing file {}: {}", fileInfo.getPath(), e.getMessage());
            }
        }

        if (!allLogs.isEmpty()) {
            sendLogsInBatches(allLogs);
        }

        log.debug("Log collection cycle completed. Processed {} files, collected {} logs", 
                processedFiles, allLogs.size());
    }

    private void sendLogsInBatches(List<LogIngestRequest> allLogs) {
        int batchSize = 100; // Fixed batch size for reliability

        int totalSent = 0;
        for (int i = 0; i < allLogs.size(); i += batchSize) {
            int end = Math.min(i + batchSize, allLogs.size());
            List<LogIngestRequest> batch = allLogs.subList(i, end);
            
            int sent = aggregationServiceClient.sendLogsBatch(batch);
            totalSent += sent;

            if (sent != batch.size()) {
                log.warn("Partial batch sent: {}/{} logs", sent, batch.size());
            }
        }

        log.info("Successfully sent {}/{} logs to aggregation service", totalSent, allLogs.size());
    }
}
