package com.shivansh.payment_ledger_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreatePaymentRequest(

    @NotBlank
    @Size(max = 100)
    String idempotencyKey,

    @NotNull
    @DecimalMin(value = "0.01")
    BigDecimal amount,

    @NotBlank
    @Size(min = 3, max = 3)
    String currency

) {
}

