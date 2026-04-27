package com.payment.service.strategy;

import com.payment.dto.PaymentResult;
import com.payment.entity.Transaction;

import java.math.BigDecimal;

/**
 * ABSTRACTION + STRATEGY PATTERN
 * ───────────────────────────────
 * PaymentStrategy is the abstract contract (interface) that hides
 * the concrete implementation details of each payment method.
 *
 * Callers work only with this interface — they don't care whether
 * money flows via UPI rails, a card network, or a wallet ledger.
 *
 * COMPOSITION: PaymentService holds a Map<PaymentMethod, PaymentStrategy>
 * and delegates to the right strategy at runtime → no switch/if-else.
 */
public interface PaymentStrategy {

    /**
     * Execute a payment for the given transaction.
     *
     * @param transaction the pending transaction to process
     * @return PaymentResult carrying success/failure details
     */
    PaymentResult execute(Transaction transaction);

    /**
     * Human-readable name of the payment method this strategy handles.
     */
    String getMethodName();

    /**
     * Per-strategy validation hook called before account debit.
     * Implementations can enforce method-specific limits or rules.
     *
     * @param amount the requested payment amount
     * @throws IllegalArgumentException if the amount is invalid for this method
     */
    void validate(BigDecimal amount);
}
