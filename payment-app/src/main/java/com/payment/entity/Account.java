package com.payment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ENCAPSULATION DEMO
 * ──────────────────
 * The `balance` field is private. External code can NEVER set it directly.
 * All balance mutations go through validated business methods:
 *   - credit(amount)  → validates amount > 0
 *   - debit(amount)   → validates amount > 0 AND sufficient balance
 *
 * This protects the invariant: balance is never negative.
 */
@Entity
@Table(name = "accounts")
@Getter
@NoArgsConstructor
@ToString(exclude = "balance")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String accountNumber;

    @Column(nullable = false)
    private String holderName;

    // ★ ENCAPSULATION: private, no public setter
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public Account(String accountNumber, String holderName, BigDecimal initialBalance) {
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative");
        }
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.balance = initialBalance;
    }

    // ★ ENCAPSULATION: balance validation inside the entity
    public synchronized void credit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Credit amount must be positive, got: " + amount);
        }
        this.balance = this.balance.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    // ★ ENCAPSULATION: insufficient-funds check inside the entity
    public synchronized void debit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Debit amount must be positive, got: " + amount);
        }
        if (this.balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                    String.format("Insufficient balance. Available: %.2f, Requested: %.2f",
                            this.balance, amount));
        }
        this.balance = this.balance.subtract(amount);
        this.updatedAt = LocalDateTime.now();
    }

    public boolean hasSufficientBalance(BigDecimal amount) {
        return this.balance.compareTo(amount) >= 0;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // ── Inner exception (keeps the domain cohesive) ──────────────────────
    public static class InsufficientFundsException extends RuntimeException {
        public InsufficientFundsException(String message) {
            super(message);
        }
    }
}
