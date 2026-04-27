package com.payment.service.impl;

import com.payment.dto.ApiResponse;
import com.payment.dto.PaymentRequestDto;
import com.payment.dto.PaymentResult;
import com.payment.entity.Account;
import com.payment.entity.Transaction;
import com.payment.entity.Transaction.TransactionStatus;
import com.payment.repository.AccountRepository;
import com.payment.repository.TransactionRepository;
import com.payment.service.strategy.PaymentStrategy;
import com.payment.service.strategy.PaymentStrategyRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * CORE PAYMENT SERVICE
 * ─────────────────────
 * Demonstrates all four OOP pillars:
 *
 * 1. ENCAPSULATION  → balance mutations are delegated to Account.debit()
 *                      which enforces the "no negative balance" invariant.
 *
 * 2. ABSTRACTION    → this service calls PaymentStrategy.execute() without
 *                      knowing whether it's UPI, CARD, etc.
 *
 * 3. POLYMORPHISM   → at runtime, strategyRegistry returns the correct
 *                      concrete PaymentStrategy via its PaymentMethod key.
 *
 * 4. COMPOSITION    → PaymentService is COMPOSED of a PaymentStrategyRegistry
 *                      (which itself composes all strategy beans), an
 *                      AccountRepository, and a TransactionRepository.
 *                      No inheritance chain needed.
 *
 * MULTITHREADING:
 * - @Async("paymentTaskExecutor") offloads payment execution to the thread pool.
 * - @Transactional with PESSIMISTIC_WRITE lock prevents race conditions on balance.
 * - CompletableFuture<> allows callers to await the result or chain callbacks.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final AccountRepository      accountRepository;
    private final TransactionRepository  transactionRepository;
    private final PaymentStrategyRegistry strategyRegistry;   // COMPOSITION

    // ── Process Payment (Async) ────────────────────────────────────────────

    @Async("paymentTaskExecutor")
    @Transactional
    public CompletableFuture<ApiResponse<String>> processPaymentAsync(PaymentRequestDto request) {
        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[{}] Payment initiated on thread: {}", txnId, Thread.currentThread().getName());

        try {
            ApiResponse<String> result = processPayment(request, txnId);
            return CompletableFuture.completedFuture(result);
        } catch (Exception e) {
            log.error("[{}] Unexpected error: {}", txnId, e.getMessage(), e);
            return CompletableFuture.completedFuture(
                    ApiResponse.error("Payment failed: " + e.getMessage()));
        }
    }

    protected ApiResponse<String> processPayment(PaymentRequestDto request, String txnId) {

        // 1. Lock account row for this transaction (prevents concurrent overdraft)
        Account account = accountRepository
                .findByAccountNumberForUpdate(request.getAccountNumber())
                .orElseThrow(() -> new RuntimeException(
                        "Account not found: " + request.getAccountNumber()));

        // 2. ENCAPSULATION: balance check is delegated to Account
        if (!account.hasSufficientBalance(request.getAmount())) {
            log.warn("[{}] Insufficient balance for account {}", txnId, request.getAccountNumber());
            return ApiResponse.error("Insufficient balance");
        }

        // 3. ABSTRACTION + POLYMORPHISM: get the right strategy at runtime
        PaymentStrategy strategy = strategyRegistry.getStrategy(request.getPaymentMethod());

        // 4. Strategy-level validation (UPI limit, card minimum, etc.)
        try {
            strategy.validate(request.getAmount());
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }

        // 5. Persist a PENDING transaction
        Transaction transaction = new Transaction(
                txnId, account, request.getAmount(),
                request.getPaymentMethod(), request.getDescription());
        transaction.setProcessedByThread(Thread.currentThread().getName());
        transactionRepository.save(transaction);

        // 6. ENCAPSULATION: debit via domain method (not raw SQL)
        account.debit(request.getAmount());
        accountRepository.save(account);

        // 7. POLYMORPHISM: execute via interface (UPI / Card / etc.)
        PaymentResult result = strategy.execute(transaction);

        // 8. Update transaction status
        transaction.setStatus(result.isSuccess() ? TransactionStatus.SUCCESS : TransactionStatus.FAILED);
        transaction.setFailureReason(result.isSuccess() ? null : result.getMessage());
        transaction.setCompletedAt(LocalDateTime.now());
        transactionRepository.save(transaction);

        log.info("[{}] Completed. Status: {}", txnId,
                result.isSuccess() ? "SUCCESS ✓" : "FAILED ✗");

        return result.isSuccess()
                ? ApiResponse.ok("Payment successful", txnId)
                : ApiResponse.error(result.getMessage());
    }

    // ── Account Operations ─────────────────────────────────────────────────

    @Transactional
    public Account createAccount(String accountNumber, String holderName,
                                  java.math.BigDecimal initialBalance) {
        if (accountRepository.existsByAccountNumber(accountNumber)) {
            throw new RuntimeException("Account already exists: " + accountNumber);
        }
        Account account = new Account(accountNumber, holderName, initialBalance);
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("Account not found: " + accountNumber));
    }

    // ── Transaction Queries ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionHistory(String accountNumber) {
        return transactionRepository
                .findByAccount_AccountNumberOrderByCreatedAtDesc(accountNumber);
    }

    @Transactional(readOnly = true)
    public Transaction getTransaction(String transactionId) {
        return transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found: " + transactionId));
    }

    @Transactional(readOnly = true)
    public long countSuccessful() {
        return transactionRepository.countByStatus(TransactionStatus.SUCCESS);
    }

    @Transactional(readOnly = true)
    public long countFailed() {
        return transactionRepository.countByStatus(TransactionStatus.FAILED);
    }
}
