package com.payment.service.strategy;

import com.payment.dto.PaymentResult;
import com.payment.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * POLYMORPHISM – Concrete Implementation #1
 * ──────────────────────────────────────────
 * UPI-specific payment logic. Simulates:
 *   - VPA (Virtual Payment Address) resolution
 *   - NPCI rail call
 *   - UPI transaction limit enforcement (₹1 lakh per txn)
 *
 * The @Component annotation registers this bean so Spring can
 * inject it into the strategy registry map automatically.
 */
@Slf4j
@Component
public class UpiPaymentStrategy implements PaymentStrategy {

    private static final BigDecimal UPI_MAX_LIMIT = new BigDecimal("100000"); // ₹1,00,000

    @Override
    public PaymentResult execute(Transaction transaction) {
        log.info("[UPI][Thread: {}] Processing ₹{} for txn: {}",
                Thread.currentThread().getName(),
                transaction.getAmount(),
                transaction.getTransactionId());

        try {
            // Simulate UPI network latency (NPCI round-trip)
            Thread.sleep(800);

            validate(transaction.getAmount());

            // Simulate VPA resolution & bank debit confirmation
            String upiRef = "UPI" + System.currentTimeMillis();
            log.info("[UPI] Success. UPI Ref: {}", upiRef);

            return PaymentResult.success(
                    transaction.getTransactionId(),
                    "UPI payment successful. Ref: " + upiRef
            );

        } catch (IllegalArgumentException e) {
            return PaymentResult.failure(transaction.getTransactionId(), e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.failure(transaction.getTransactionId(), "UPI processing interrupted");
        }
    }

    @Override
    public String getMethodName() {
        return "UPI";
    }

    @Override
    public void validate(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("UPI minimum transaction is ₹1");
        }
        if (amount.compareTo(UPI_MAX_LIMIT) > 0) {
            throw new IllegalArgumentException(
                    "UPI limit exceeded. Max allowed: ₹" + UPI_MAX_LIMIT);
        }
    }
}
