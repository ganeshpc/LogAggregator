package com.logaggregator.collector.parser;

import com.logaggregator.collector.dto.LogIngestRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for log file lines into LogIngestRequest DTOs.
 * Supports common log formats including SLF4J/log4j patterns.
 */
@Component
@Slf4j
public class LogParser {

    // Pattern for standard SLF4J format: 2024-01-01 10:00:00.000 [thread] LEVEL logger - message
    private static final Pattern SLF4J_PATTERN = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d{1,3})?)\\s*" +
            "(?:\\[([^\\]]+)\\])?\\s*" +
            "(TRACE|DEBUG|INFO|WARN|WARNING|ERROR|FATAL)\\s+" +
            "([^\\s-]+)\\s*-?\\s*(.*)$",
            Pattern.CASE_INSENSITIVE
    );

    // Pattern for simple format: LEVEL message
    private static final Pattern SIMPLE_PATTERN = Pattern.compile(
            "^(TRACE|DEBUG|INFO|WARN|WARNING|ERROR|FATAL)\\s*[:\\-]?\\s*(.*)$",
            Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter[] DATE_FORMATTERS = new DateTimeFormatter[]{
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    };

    public List<LogIngestRequest> parseLines(String serviceName, List<String> lines) {
        List<LogIngestRequest> requests = new ArrayList<>();
        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            try {
                LogIngestRequest request = parseLine(serviceName, line);
                if (request != null) {
                    requests.add(request);
                }
            } catch (Exception e) {
                log.warn("Failed to parse log line: {}", e.getMessage());
                // Create a fallback log entry for unparseable lines
                requests.add(createFallbackEntry(serviceName, line));
            }
        }
        return requests;
    }

    public LogIngestRequest parseLine(String serviceName, String line) {
        if (line == null || line.trim().isEmpty()) {
            return createFallbackEntry(serviceName, line != null ? line : "");
        }
        
        Matcher slf4jMatcher = SLF4J_PATTERN.matcher(line);
        if (slf4jMatcher.matches()) {
            return buildFromSlf4jMatch(serviceName, slf4jMatcher, line);
        }

        Matcher simpleMatcher = SIMPLE_PATTERN.matcher(line);
        if (simpleMatcher.matches()) {
            return buildFromSimpleMatch(serviceName, simpleMatcher, line);
        }

        // If no pattern matches, treat the whole line as INFO level message
        return createFallbackEntry(serviceName, line);
    }

    private LogIngestRequest buildFromSlf4jMatch(String serviceName, Matcher matcher, String line) {
        LocalDateTime timestamp = parseTimestamp(matcher.group(1));
        String threadName = matcher.group(2);
        String level = normalizeLogLevel(matcher.group(3));
        String logger = matcher.group(4);
        String message = matcher.group(5);

        if (message == null || message.isBlank()) {
            message = line;
        }

        return LogIngestRequest.builder()
                .serviceName(serviceName)
                .logLevel(level)
                .message(message)
                .timestamp(timestamp != null ? timestamp : LocalDateTime.now())
                .threadName(threadName)
                .sourceFile(logger)
                .build();
    }

    private LogIngestRequest buildFromSimpleMatch(String serviceName, Matcher matcher, String line) {
        String level = normalizeLogLevel(matcher.group(1));
        String message = matcher.group(2);

        return LogIngestRequest.builder()
                .serviceName(serviceName)
                .logLevel(level)
                .message(message.isBlank() ? line : message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private LogIngestRequest createFallbackEntry(String serviceName, String line) {
        return LogIngestRequest.builder()
                .serviceName(serviceName)
                .logLevel("INFO")
                .message(line)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private LocalDateTime parseTimestamp(String timestampStr) {
        if (timestampStr == null) {
            return null;
        }
        // Replace space with T for ISO format if needed
        String normalized = timestampStr.replace(' ', 'T');
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private String normalizeLogLevel(String level) {
        if (level == null) {
            return "INFO";
        }
        String upper = level.toUpperCase();
        if ("WARNING".equals(upper)) {
            return "WARN";
        }
        return upper;
    }
}
