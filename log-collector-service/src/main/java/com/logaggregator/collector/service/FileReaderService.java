package com.logaggregator.collector.service;

import com.logaggregator.collector.config.CollectorProperties;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Service for reading log files from configured directories.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FileReaderService {

    private final CollectorProperties collectorProperties;

    public List<LogFileInfo> discoverLogFiles() {
        List<LogFileInfo> allFiles = new ArrayList<>();
        
        if (collectorProperties.getLogSources() == null) {
            log.warn("No log sources configured");
            return allFiles;
        }

        for (CollectorProperties.LogSourceConfig source : collectorProperties.getLogSources()) {
            try {
                List<Path> files = scanDirectory(source);
                for (Path file : files) {
                    allFiles.add(LogFileInfo.builder()
                            .serviceName(source.getName())
                            .path(file)
                            .source(source)
                            .build());
                }
            } catch (IOException e) {
                log.error("Error scanning directory {}: {}", source.getPath(), e.getMessage());
            }
        }
        
        return allFiles;
    }

    private List<Path> scanDirectory(CollectorProperties.LogSourceConfig source) throws IOException {
        Path dir = Paths.get(source.getPath()).toAbsolutePath().normalize();
        
        if (!Files.exists(dir)) {
            log.debug("Directory does not exist: {}", dir);
            return Collections.emptyList();
        }

        String pattern = source.getPattern().replace("*", ".*").replace("?", ".");
        Pattern filePattern = Pattern.compile(pattern);

        try (Stream<Path> paths = Files.list(dir)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(p -> filePattern.matcher(p.getFileName().toString()).matches())
                    .limit(collectorProperties.getMaxFilesPerScan())
                    .toList();
        }
    }

    public List<String> readLastLines(Path filePath, int maxLines) {
        List<String> lines = new ArrayList<>();
        try {
            List<String> allLines = Files.readAllLines(filePath);
            int start = Math.max(0, allLines.size() - maxLines);
            lines = new ArrayList<>(allLines.subList(start, allLines.size()));
        } catch (IOException e) {
            log.error("Error reading file {}: {}", filePath, e.getMessage());
        }
        return lines;
    }

    @Data
    @Builder
    public static class LogFileInfo {
        private String serviceName;
        private Path path;
        private CollectorProperties.LogSourceConfig source;
    }
}
