package com.shivansh.payment_ledger_service.dto;

import com.shivansh.payment_ledger_service.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
    Long id,
    String idempotencyKey,
    BigDecimal amount,
    String currency,
    PaymentStatus status,
    Instant createdAt
) {
}