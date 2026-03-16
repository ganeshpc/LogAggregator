package com.logaggregator.collector.parser;

import com.logaggregator.collector.dto.LogIngestRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogParserTest {

    private LogParser logParser;

    @BeforeEach
    void setUp() {
        logParser = new LogParser();
    }

    @Test
    void parseLine_Slf4jFormat_Success() {
        String line = "2024-01-15 10:30:45.123 [main] INFO com.example.MyClass - This is a test message";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result).isNotNull();
        assertThat(result.getServiceName()).isEqualTo("test-service");
        assertThat(result.getLogLevel()).isEqualTo("INFO");
        assertThat(result.getMessage()).isEqualTo("This is a test message");
        assertThat(result.getThreadName()).isEqualTo("main");
        assertThat(result.getSourceFile()).isEqualTo("com.example.MyClass");
        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void parseLine_Slf4jFormat_ErrorLevel() {
        String line = "2024-01-15 10:30:45.123 [worker-1] ERROR com.example.Service - Database connection failed";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("ERROR");
        assertThat(result.getMessage()).isEqualTo("Database connection failed");
    }

    @Test
    void parseLine_Slf4jFormat_WarnLevel() {
        String line = "2024-01-15 10:30:45.123 [worker-2] WARN com.example.Util - Deprecated method called";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("WARN");
    }

    @Test
    void parseLine_Slf4jFormat_DebugLevel() {
        String line = "2024-01-15 10:30:45.123 [scheduler] DEBUG com.example.Task - Processing batch 123";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("DEBUG");
    }

    @Test
    void parseLine_Slf4jFormat_TraceLevel() {
        String line = "2024-01-15 10:30:45.123 [http-thread] TRACE com.example.Filter - Request received";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("TRACE");
    }

    @Test
    void parseLine_Slf4jFormat_FatalLevel() {
        String line = "2024-01-15 10:30:45.123 [main] FATAL com.example.Boot - System initialization failed";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("FATAL");
    }

    @Test
    void parseLine_Slf4jFormat_WarningNormalized() {
        String line = "2024-01-15 10:30:45.123 [main] WARNING com.example.Class - Some warning";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("WARN");  // Should normalize to WARN
    }

    @Test
    void parseLine_Slf4jFormat_IsoTimestamp() {
        String line = "2024-01-15T10:30:45.123 [main] INFO com.example.Class - Message with ISO timestamp";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void parseLine_SimpleFormat_Success() {
        String line = "INFO Simple message without timestamp";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result).isNotNull();
        assertThat(result.getServiceName()).isEqualTo("test-service");
        assertThat(result.getLogLevel()).isEqualTo("INFO");
        assertThat(result.getMessage()).isEqualTo("Simple message without timestamp");
        assertThat(result.getTimestamp()).isNotNull();  // Should auto-generate
    }

    @Test
    void parseLine_SimpleFormat_WithColon() {
        String line = "ERROR: This is an error message";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("ERROR");
        assertThat(result.getMessage()).isEqualTo("This is an error message");
    }

    @Test
    void parseLine_SimpleFormat_WithDash() {
        String line = "DEBUG - Debug information here";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getLogLevel()).isEqualTo("DEBUG");
        assertThat(result.getMessage()).isEqualTo("Debug information here");
    }

    @Test
    void parseLine_NoFormatMatch_FallbackToInfo() {
        String line = "This is just a plain text log without level";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result).isNotNull();
        assertThat(result.getLogLevel()).isEqualTo("INFO");  // Default fallback
        assertThat(result.getMessage()).isEqualTo(line);
    }

    @Test
    void parseLine_EmptyLine() {
        String line = "";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        // Empty lines should return fallback entry
        assertThat(result).isNotNull();
        assertThat(result.getLogLevel()).isEqualTo("INFO");
    }

    @Test
    void parseLine_WhitespaceOnly() {
        String line = "   ";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result).isNotNull();
        assertThat(result.getLogLevel()).isEqualTo("INFO");
    }

    @Test
    void parseLine_NullLine() {
        LogIngestRequest result = logParser.parseLine("test-service", null);

        assertThat(result).isNotNull();
        assertThat(result.getLogLevel()).isEqualTo("INFO");
    }

    @Test
    void parseLines_MultipleLines() {
        List<String> lines = Arrays.asList(
                "2024-01-15 10:30:45.123 [main] INFO com.example.Class - First message",
                "2024-01-15 10:30:46.456 [worker] ERROR com.example.Service - Second message",
                "INFO Simple third message"
        );

        List<LogIngestRequest> results = logParser.parseLines("test-service", lines);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getLogLevel()).isEqualTo("INFO");
        assertThat(results.get(1).getLogLevel()).isEqualTo("ERROR");
        assertThat(results.get(2).getLogLevel()).isEqualTo("INFO");
    }

    @Test
    void parseLines_EmptyList() {
        List<LogIngestRequest> results = logParser.parseLines("test-service", Collections.emptyList());

        assertThat(results).isEmpty();
    }

    @Test
    void parseLines_WithEmptyLines() {
        List<String> lines = Arrays.asList(
                "2024-01-15 10:30:45.123 [main] INFO com.example.Class - First message",
                "",
                "   ",
                "2024-01-15 10:30:46.456 [worker] ERROR com.example.Service - Second message"
        );

        List<LogIngestRequest> results = logParser.parseLines("test-service", lines);

        // Should skip empty/whitespace-only lines
        assertThat(results).hasSize(2);
    }

    @Test
    void parseLines_MixedFormats() {
        List<String> lines = Arrays.asList(
                "2024-01-15T10:30:45 [main] INFO com.example.Class - ISO timestamp format",
                "2024-01-15 10:30:45.123 [main] INFO com.example.Class - Standard format",
                "WARN Simple warning",
                "Just a plain message"
        );

        List<LogIngestRequest> results = logParser.parseLines("test-service", lines);

        assertThat(results).hasSize(4);
        assertThat(results.get(0).getLogLevel()).isEqualTo("INFO");
        assertThat(results.get(1).getLogLevel()).isEqualTo("INFO");
        assertThat(results.get(2).getLogLevel()).isEqualTo("WARN");
        assertThat(results.get(3).getLogLevel()).isEqualTo("INFO");  // Fallback
    }

    @Test
    void parseLine_MessageWithSpecialCharacters() {
        String line = "2024-01-15 10:30:45.123 [main] INFO com.example.Class - Message with special chars: @#$%^&*(){}[]";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getMessage()).isEqualTo("Message with special chars: @#$%^&*(){}[]");
    }

    @Test
    void parseLine_MessageWithJson() {
        String line = "2024-01-15 10:30:45.123 [main] INFO com.example.Class - Response: {\"status\":\"ok\",\"id\":123}";

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getMessage()).isEqualTo("Response: {\"status\":\"ok\",\"id\":123}");
    }

    @Test
    void parseLine_VeryLongMessage() {
        String longMessage = "a".repeat(5000);
        String line = "2024-01-15 10:30:45.123 [main] INFO com.example.Class - " + longMessage;

        LogIngestRequest result = logParser.parseLine("test-service", line);

        assertThat(result.getMessage()).hasSize(longMessage.length());
    }
}
