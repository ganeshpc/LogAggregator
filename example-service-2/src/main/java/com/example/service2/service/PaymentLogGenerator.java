package com.example.service2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Service simulating payment processing logs.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentLogGenerator {

    private static final String SERVICE_NAME = "example-service-2";
    private final SecureRandom random = new SecureRandom();

    private static final String[] PAYMENT_METHODS = {"credit_card", "paypal", "bank_transfer", "crypto"};
    private static final String[] CURRENCIES = {"USD", "EUR", "GBP", "JPY"};
    private static final String[] MERCHANTS = {"Store_A", "Store_B", "Store_C", "Online_Shop"};

    @Scheduled(fixedRate = 4000)
    public void generatePaymentLogs() {
        String txnId = generateTxnId();
        String method = PAYMENT_METHODS[random.nextInt(PAYMENT_METHODS.length)];
        String currency = CURRENCIES[random.nextInt(CURRENCIES.length)];
        BigDecimal amount = BigDecimal.valueOf(random.nextDouble() * 1000).setScale(2, RoundingMode.HALF_UP);
        String merchant = MERCHANTS[random.nextInt(MERCHANTS.length)];

        log.info("Payment initiated: txnId={}, method={}, amount={} {}, merchant={}", 
                txnId, method, amount, currency, merchant);
        
        // Simulate processing delay
        try {
            Thread.sleep(random.nextInt(50));
        } catch (InterruptedException ignored) {}

        // 90% success rate
        if (random.nextInt(100) < 90) {
            log.info("Payment completed: txnId={}, status=SUCCESS, processingTime={}ms", 
                    txnId, random.nextInt(500) + 50);
        } else {
            log.warn("Payment declined: txnId={}, reason=INSUFFICIENT_FUNDS", txnId);
        }
    }

    @Scheduled(fixedRate = 10000)
    public void generateFraudDetectionLogs() {
        if (random.nextInt(100) < 30) {
            String txnId = generateTxnId();
            int riskScore = random.nextInt(100);
            if (riskScore > 70) {
                log.warn("High risk transaction detected: txnId={}, riskScore={}, flagged=true", 
                        txnId, riskScore);
            } else {
                log.debug("Fraud check passed: txnId={}, riskScore={}", txnId, riskScore);
            }
        }
    }

    @Scheduled(fixedRate = 25000)
    public void generateRefundLogs() {
        if (random.nextInt(100) < 15) {
            String txnId = generateTxnId();
            BigDecimal refundAmount = BigDecimal.valueOf(random.nextDouble() * 200).setScale(2, RoundingMode.HALF_UP);
            log.info("Refund processed: originalTxnId={}, refundAmount={}, status=COMPLETED", 
                    txnId, refundAmount);
        }
    }

    @Scheduled(fixedRate = 45000)
    public void generateErrorLogs() {
        if (random.nextInt(100) < 10) {
            String[] errors = {"GatewayTimeout", "CardDeclined", "NetworkError"};
            String error = errors[random.nextInt(errors.length)];
            log.error("Payment gateway error: {}, retryScheduled=true", error);
        }
    }

    @Scheduled(fixedRate = 180000)
    public void generateAuditLogs() {
        log.info("Daily settlement summary: totalTransactions={}, totalAmount={}USD, fees={}USD", 
                random.nextInt(10000) + 1000,
                BigDecimal.valueOf(random.nextDouble() * 500000).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(random.nextDouble() * 5000).setScale(2, RoundingMode.HALF_UP));
    }

    private String generateTxnId() {
        return "TXN-" + System.currentTimeMillis() + "-" + random.nextInt(10000);
    }
}
