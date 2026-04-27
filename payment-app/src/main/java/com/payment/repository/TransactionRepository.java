package com.payment.repository;

import com.payment.entity.Transaction;
import com.payment.entity.Transaction.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTransactionId(String transactionId);

    List<Transaction> findByAccount_AccountNumberOrderByCreatedAtDesc(String accountNumber);

    List<Transaction> findByStatusOrderByCreatedAtDesc(TransactionStatus status);

    long countByStatus(TransactionStatus status);
}
