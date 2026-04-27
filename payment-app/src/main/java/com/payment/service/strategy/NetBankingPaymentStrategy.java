package com.payment.service.strategy;

import com.payment.dto.PaymentResult;
import com.payment.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * POLYMORPHISM – Concrete Implementation #3: NetBanking
 */
@Slf4j
@Component
public class NetBankingPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentResult execute(Transaction transaction) {
        log.info("[NETBANKING][Thread: {}] Processing ₹{} for txn: {}",
                Thread.currentThread().getName(),
                transaction.getAmount(),
                transaction.getTransactionId());

        try {
            Thread.sleep(1500); // Bank redirect + OTP simulation
            validate(transaction.getAmount());

            String neftRef = "NEFT" + System.nanoTime();
            log.info("[NETBANKING] Transfer complete. Ref: {}", neftRef);

            return PaymentResult.success(
                    transaction.getTransactionId(),
                    "NetBanking transfer successful. NEFT Ref: " + neftRef
            );
        } catch (IllegalArgumentException e) {
            return PaymentResult.failure(transaction.getTransactionId(), e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.failure(transaction.getTransactionId(), "NetBanking interrupted");
        }
    }

    @Override
    public String getMethodName() { return "NETBANKING"; }

    @Override
    public void validate(BigDecimal amount) {
        if (amount.compareTo(new BigDecimal("100")) < 0) {
            throw new IllegalArgumentException("NetBanking minimum is ₹100");
        }
    }
}
