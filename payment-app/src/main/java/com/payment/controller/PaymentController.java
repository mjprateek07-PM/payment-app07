package com.payment.controller;

import com.payment.dto.AccountRequestDto;
import com.payment.dto.ApiResponse;
import com.payment.dto.PaymentRequestDto;
import com.payment.entity.Account;
import com.payment.entity.Transaction;
import com.payment.service.impl.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * REST API layer.
 * All payment processing goes async so the HTTP thread is freed immediately.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // ── Account Endpoints ──────────────────────────────────────────────────

    /**
     * POST /api/v1/accounts
     * Create a new account with an initial balance.
     */
    @PostMapping("/accounts")
    public ResponseEntity<ApiResponse<Account>> createAccount(
            @Valid @RequestBody AccountRequestDto request) {
        Account account = paymentService.createAccount(
                request.getAccountNumber(),
                request.getHolderName(),
                request.getInitialBalance());
        return ResponseEntity.ok(ApiResponse.ok("Account created", account));
    }

    /**
     * GET /api/v1/accounts/{accountNumber}
     * Retrieve account details and balance.
     */
    @GetMapping("/accounts/{accountNumber}")
    public ResponseEntity<ApiResponse<Account>> getAccount(
            @PathVariable String accountNumber) {
        Account account = paymentService.getAccount(accountNumber);
        return ResponseEntity.ok(ApiResponse.ok("Account fetched", account));
    }

    // ── Payment Endpoints ──────────────────────────────────────────────────

    /**
     * POST /api/v1/payments
     * Initiates an async payment. Returns a transaction ID immediately.
     * The actual processing happens in the PaymentExecutor thread pool.
     */
    @PostMapping("/payments")
    public CompletableFuture<ResponseEntity<ApiResponse<String>>> pay(
            @Valid @RequestBody PaymentRequestDto request) {
        log.info("Payment request received for account: {} via {}",
                request.getAccountNumber(), request.getPaymentMethod());

        return paymentService.processPaymentAsync(request)
                .thenApply(ResponseEntity::ok);
    }

    /**
     * GET /api/v1/payments/{transactionId}
     * Poll the status of a previously submitted payment.
     */
    @GetMapping("/payments/{transactionId}")
    public ResponseEntity<ApiResponse<Transaction>> getTransaction(
            @PathVariable String transactionId) {
        Transaction txn = paymentService.getTransaction(transactionId);
        return ResponseEntity.ok(ApiResponse.ok("Transaction fetched", txn));
    }

    /**
     * GET /api/v1/accounts/{accountNumber}/transactions
     * Full transaction history for an account.
     */
    @GetMapping("/accounts/{accountNumber}/transactions")
    public ResponseEntity<ApiResponse<List<Transaction>>> getHistory(
            @PathVariable String accountNumber) {
        List<Transaction> history = paymentService.getTransactionHistory(accountNumber);
        return ResponseEntity.ok(ApiResponse.ok("History fetched", history));
    }

    // ── Dashboard / Stats ──────────────────────────────────────────────────

    /**
     * GET /api/v1/stats
     * Quick success/failure counts for monitoring.
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Long>>> stats() {
        Map<String, Long> stats = Map.of(
                "successfulPayments", paymentService.countSuccessful(),
                "failedPayments",     paymentService.countFailed()
        );
        return ResponseEntity.ok(ApiResponse.ok("Stats", stats));
    }
}
