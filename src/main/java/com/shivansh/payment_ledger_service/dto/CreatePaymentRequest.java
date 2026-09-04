package com.shivansh.payment_ledger_service.dto;

import java.math.BigDecimal;

public record CreatePaymentRequest(
    String idempotencyKey,
    BigDecimal amount,
    String currency
) {
}