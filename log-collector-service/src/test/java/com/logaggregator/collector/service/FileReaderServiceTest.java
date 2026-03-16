package com.logaggregator.collector.service;

import com.logaggregator.collector.config.CollectorProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class FileReaderServiceTest {

    private FileReaderService fileReaderService;
    private CollectorProperties collectorProperties;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        collectorProperties = new CollectorProperties();
        collectorProperties.setPollIntervalSeconds(10);
        collectorProperties.setMaxFilesPerScan(50);
        collectorProperties.setTailLines(1000);
        fileReaderService = new FileReaderService(collectorProperties);
    }

    @Test
    void discoverLogFiles_NoSourcesConfigured() {
        collectorProperties.setLogSources(null);

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).isEmpty();
    }

    @Test
    void discoverLogFiles_NoSourcesEmpty() {
        collectorProperties.setLogSources(Collections.emptyList());

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).isEmpty();
    }

    @Test
    void discoverLogFiles_SingleSource_Success() throws IOException {
        // Create test directory with log files
        Path logDir = tempDir.resolve("logs");
        Files.createDirectories(logDir);
        Files.createFile(logDir.resolve("app.log"));
        Files.createFile(logDir.resolve("error.log"));

        CollectorProperties.LogSourceConfig source = new CollectorProperties.LogSourceConfig();
        source.setName("test-service");
        source.setPath(logDir.toString());
        source.setPattern("*.log");
        collectorProperties.setLogSources(Collections.singletonList(source));

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getServiceName()).isEqualTo("test-service");
    }

    @Test
    void discoverLogFiles_MultipleSources() throws IOException {
        Path logDir1 = tempDir.resolve("logs1");
        Path logDir2 = tempDir.resolve("logs2");
        Files.createDirectories(logDir1);
        Files.createDirectories(logDir2);
        Files.createFile(logDir1.resolve("app.log"));
        Files.createFile(logDir2.resolve("service.log"));

        CollectorProperties.LogSourceConfig source1 = new CollectorProperties.LogSourceConfig();
        source1.setName("service-1");
        source1.setPath(logDir1.toString());
        source1.setPattern("*.log");

        CollectorProperties.LogSourceConfig source2 = new CollectorProperties.LogSourceConfig();
        source2.setName("service-2");
        source2.setPath(logDir2.toString());
        source2.setPattern("*.log");

        collectorProperties.setLogSources(List.of(source1, source2));

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).hasSize(2);
    }

    @Test
    void discoverLogFiles_DirectoryDoesNotExist() {
        CollectorProperties.LogSourceConfig source = new CollectorProperties.LogSourceConfig();
        source.setName("test-service");
        source.setPath("/nonexistent/path");
        source.setPattern("*.log");
        collectorProperties.setLogSources(Collections.singletonList(source));

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).isEmpty();
    }

    @Test
    void discoverLogFiles_PatternFiltering() throws IOException {
        Path logDir = tempDir.resolve("logs");
        Files.createDirectories(logDir);
        Files.createFile(logDir.resolve("app.log"));
        Files.createFile(logDir.resolve("app.txt"));
        Files.createFile(logDir.resolve("error.log"));

        CollectorProperties.LogSourceConfig source = new CollectorProperties.LogSourceConfig();
        source.setName("test-service");
        source.setPath(logDir.toString());
        source.setPattern("*.log");  // Should only match .log files
        collectorProperties.setLogSources(Collections.singletonList(source));

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).hasSize(2);  // app.log and error.log
    }

    @Test
    void discoverLogFiles_MaxFilesLimit() throws IOException {
        Path logDir = tempDir.resolve("logs");
        Files.createDirectories(logDir);
        
        // Create more files than the limit
        for (int i = 0; i < 60; i++) {
            Files.createFile(logDir.resolve("file" + i + ".log"));
        }

        CollectorProperties.LogSourceConfig source = new CollectorProperties.LogSourceConfig();
        source.setName("test-service");
        source.setPath(logDir.toString());
        source.setPattern("*.log");
        collectorProperties.setLogSources(Collections.singletonList(source));
        collectorProperties.setMaxFilesPerScan(10);  // Limit to 10

        List<FileReaderService.LogFileInfo> result = fileReaderService.discoverLogFiles();

        assertThat(result).hasSizeLessThanOrEqualTo(10);
    }

    @Test
    void readLastLines_Success() throws IOException {
        Path logFile = tempDir.resolve("test.log");
        List<String> lines = List.of(
                "Line 1",
                "Line 2",
                "Line 3",
                "Line 4",
                "Line 5"
        );
        Files.write(logFile, lines);

        List<String> result = fileReaderService.readLastLines(logFile, 3);

        assertThat(result).hasSize(3);
        assertThat(result.get(0)).isEqualTo("Line 3");
        assertThat(result.get(1)).isEqualTo("Line 4");
        assertThat(result.get(2)).isEqualTo("Line 5");
    }

    @Test
    void readLastLines_MoreThanAvailable() throws IOException {
        Path logFile = tempDir.resolve("test.log");
        List<String> lines = List.of("Line 1", "Line 2");
        Files.write(logFile, lines);

        List<String> result = fileReaderService.readLastLines(logFile, 10);

        assertThat(result).hasSize(2);
    }

    @Test
    void readLastLines_EmptyFile() throws IOException {
        Path logFile = tempDir.resolve("test.log");
        Files.createFile(logFile);

        List<String> result = fileReaderService.readLastLines(logFile, 10);

        assertThat(result).isEmpty();
    }

    @Test
    void readLastLines_FileDoesNotExist() {
        Path nonExistentFile = tempDir.resolve("nonexistent.log");

        List<String> result = fileReaderService.readLastLines(nonExistentFile, 10);

        assertThat(result).isEmpty();
    }

    @Test
    void readLastLines_LargeFile() throws IOException {
        Path logFile = tempDir.resolve("large.log");
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            content.append("Log line ").append(i).append("\n");
        }
        Files.writeString(logFile, content.toString());

        List<String> result = fileReaderService.readLastLines(logFile, 20);

        assertThat(result).hasSize(20);
        assertThat(result.get(0)).startsWith("Log line 80");
        assertThat(result.get(19)).startsWith("Log line 99");
    }
}
