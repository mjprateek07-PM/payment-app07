package com.payment.dto;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class PaymentResult {

    private final String transactionId;
    private final boolean success;
    private final String message;
    private final LocalDateTime processedAt;

    private PaymentResult(String transactionId, boolean success, String message) {
        this.transactionId = transactionId;
        this.success = success;
        this.message = message;
        this.processedAt = LocalDateTime.now();
    }

    public static PaymentResult success(String transactionId, String message) {
        return new PaymentResult(transactionId, true, message);
    }

    public static PaymentResult failure(String transactionId, String reason) {
        return new PaymentResult(transactionId, false, reason);
    }
}
