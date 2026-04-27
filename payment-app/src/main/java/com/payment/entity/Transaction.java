package com.payment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_txn_account", columnList = "account_id"),
    @Index(name = "idx_txn_status",  columnList = "status"),
    @Index(name = "idx_txn_created", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String transactionId;   // UUID – external reference

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;   // UPI | CARD | NETBANKING | WALLET

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;      // PENDING | SUCCESS | FAILED

    @Column(nullable = false)
    private String description;

    private String failureReason;          // Populated on failure

    @Column(nullable = false)
    private String processedByThread;      // Which thread handled this

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    public Transaction(String transactionId, Account account, BigDecimal amount,
                       PaymentMethod paymentMethod, String description) {
        this.transactionId = transactionId;
        this.account = account;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.description = description;
        this.status = TransactionStatus.PENDING;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    // ── Enums ──────────────────────────────────────────────────────────────
    public enum PaymentMethod { UPI, CARD, NETBANKING, WALLET }

    public enum TransactionStatus { PENDING, SUCCESS, FAILED }
}
