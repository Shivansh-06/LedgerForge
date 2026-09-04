package com.shivansh.payment_ledger_service.dto;

import com.shivansh.payment_ledger_service.entity.LedgerEntryType;

import java.math.BigDecimal;
import java.time.Instant;

public record LedgerEntryResponse(
    Long id,
    String account,
    LedgerEntryType entryType,
    BigDecimal amount,
    Instant createdAt
) {
}