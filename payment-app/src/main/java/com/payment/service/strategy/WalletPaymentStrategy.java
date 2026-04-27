package com.payment.service.strategy;

import com.payment.dto.PaymentResult;
import com.payment.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * POLYMORPHISM – Concrete Implementation #4: Wallet
 */
@Slf4j
@Component
public class WalletPaymentStrategy implements PaymentStrategy {

    private static final BigDecimal WALLET_MAX = new BigDecimal("20000");

    @Override
    public PaymentResult execute(Transaction transaction) {
        log.info("[WALLET][Thread: {}] Processing ₹{} for txn: {}",
                Thread.currentThread().getName(),
                transaction.getAmount(),
                transaction.getTransactionId());

        try {
            Thread.sleep(300); // Wallets are fastest – in-app ledger
            validate(transaction.getAmount());

            String walletRef = "WLT" + System.currentTimeMillis();
            log.info("[WALLET] Debited. Ref: {}", walletRef);

            return PaymentResult.success(
                    transaction.getTransactionId(),
                    "Wallet payment successful. Ref: " + walletRef
            );
        } catch (IllegalArgumentException e) {
            return PaymentResult.failure(transaction.getTransactionId(), e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return PaymentResult.failure(transaction.getTransactionId(), "Wallet processing interrupted");
        }
    }

    @Override
    public String getMethodName() { return "WALLET"; }

    @Override
    public void validate(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Wallet minimum is ₹1");
        }
        if (amount.compareTo(WALLET_MAX) > 0) {
            throw new IllegalArgumentException("Wallet limit: ₹" + WALLET_MAX);
        }
    }
}
