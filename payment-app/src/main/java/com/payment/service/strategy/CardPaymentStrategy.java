package com.payment.service.strategy;

import com.payment.dto.PaymentResult;
import com.payment.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * POLYMORPHISM – Concrete Implementation #2
 * ──────────────────────────────────────────
 * Card payment (Debit/Credit) logic. Simulates:
 *   - Card tokenisation
 *   - Visa/Mastercard network authorization
 *   - 3DS (3D Secure) challenge
 *
 * Notice: same interface, completely different internal behaviour.
 * The PaymentService doesn't know or care which class it's calling.
 */
@Slf4j
@Component
public class CardPaymentStrategy implements PaymentStrategy {

    private static final BigDecimal CARD_MAX_LIMIT = new BigDecimal("500000"); // ₹5,00,000

    @Override
    public PaymentResult execute(Transaction transaction) {
        log.info("[CARD][Thread: {}] Processing ₹{} for txn: {}",
                Thread.currentThread().getName(),
                transaction.getAmount(),
                transaction.getTransactionId());

        try {
            // Simulate card-network latency (higher than UPI due to 3DS)
            Thread.sleep(1200);

            validate(transaction.getAmount());

            // Simulate card authorization
            String authCode = "AUTH" + (int)(Math.random() * 900000 + 100000);
            log.info("[CARD] Authorised. Auth Code: {}", authCode);

            return PaymentResult.success(
                    transaction.getTransactionId(),
                    "Card payment authorised. Auth Code: " + authCode
            );

        } catch (IllegalArgumentException e) {
            return PaymentResult.failure(transaction.getTransactionId(), e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.failure(transaction.getTransactionId(), "Card processing interrupted");
        }
    }

    @Override
    public String getMethodName() {
        return "CARD";
    }

    @Override
    public void validate(BigDecimal amount) {
        if (amount.compareTo(new BigDecimal("10")) < 0) {
            throw new IllegalArgumentException("Card minimum transaction is ₹10");
        }
        if (amount.compareTo(CARD_MAX_LIMIT) > 0) {
            throw new IllegalArgumentException(
                    "Card limit exceeded. Max allowed: ₹" + CARD_MAX_LIMIT);
        }
    }
}
