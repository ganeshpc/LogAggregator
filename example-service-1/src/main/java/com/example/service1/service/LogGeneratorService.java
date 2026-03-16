package com.example.service1.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service that generates sample logs for demonstration purposes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LogGeneratorService {

    private static final String SERVICE_NAME = "example-service-1";
    private final SecureRandom random = new SecureRandom();
    private final AtomicLong requestCounter = new AtomicLong(0);

    private static final String[] USERS = {"alice", "bob", "charlie", "diana", "eve"};
    private static final String[] ACTIONS = {"login", "logout", "purchase", "view_product", "update_profile"};
    private static final String[] PRODUCTS = {"laptop", "phone", "tablet", "watch", "headphones"};

    @Scheduled(fixedRate = 5000)
    public void generateInfoLogs() {
        long count = requestCounter.incrementAndGet();
        String user = USERS[random.nextInt(USERS.length)];
        String action = ACTIONS[random.nextInt(ACTIONS.length)];
        String product = PRODUCTS[random.nextInt(PRODUCTS.length)];

        log.info("User '{}' performed action '{}' on product '{}', requestId={}", 
                user, action, product, count);
    }

    @Scheduled(fixedRate = 15000)
    public void generateDebugLogs() {
        log.debug("Cache lookup completed in {}ms, hitRate={}%", 
                random.nextInt(100), random.nextInt(100));
        log.debug("Processing batch of {} items for queue 'notifications'", 
                random.nextInt(50) + 1);
    }

    @Scheduled(fixedRate = 30000)
    public void generateWarnLogs() {
        if (random.nextBoolean()) {
            log.warn("Slow query detected: execution time {}ms exceeds threshold", 
                    random.nextInt(2000) + 500);
        } else {
            log.warn("Connection pool utilization at {}%", random.nextInt(30) + 70);
        }
    }

    @Scheduled(fixedRate = 60000)
    public void generateErrorLogs() {
        if (random.nextInt(100) < 20) {
            String errorType = random.nextBoolean() ? "TimeoutException" : "DatabaseException";
            log.error("Operation failed: {} - retry attempt {}", 
                    errorType, random.nextInt(3) + 1);
        }
    }

    @Scheduled(fixedRate = 120000)
    public void generateTraceLogs() {
        log.trace("Method entry: processRequest(userId={}, correlationId={})", 
                random.nextInt(10000), generateCorrelationId());
        log.trace("Method exit: processRequest completed in {}ms", random.nextInt(100));
    }

    private String generateCorrelationId() {
        return String.format("%08x-%04x", random.nextInt(), random.nextInt(0xFFFF));
    }
}
