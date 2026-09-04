package com.shivansh.payment_ledger_service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import com.shivansh.payment_ledger_service.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class PaymentCreationIntegrationTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Test
    void shouldCreatePaymentAndPersistBalancedLedger() {
        String idempotencyKey =
            "E2E-" + System.nanoTime();

        CreatePaymentRequest request = new CreatePaymentRequest(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR"
        );

        PaymentResponse response =
            paymentService.createPayment(request);

        assertNotNull(response.id());

        assertEquals(
            idempotencyKey,
            response.idempotencyKey()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            response.amount()
        );

        assertEquals(
            "INR",
            response.currency()
        );

        assertEquals(
            "COMPLETED",
            response.status().name()
        );

        assertEquals(
            1,
            paymentRepository
                .findByIdempotencyKey(idempotencyKey)
                .stream()
                .count()
        );

        List<LedgerEntry> ledgerEntries =
            ledgerEntryRepository.findByPaymentId(
                response.id()
            );

        assertEquals(2, ledgerEntries.size());

        BigDecimal debitTotal = ledgerEntries.stream()
            .filter(entry ->
                entry.getEntryType().name().equals("DEBIT")
            )
            .map(LedgerEntry::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal creditTotal = ledgerEntries.stream()
            .filter(entry ->
                entry.getEntryType().name().equals("CREDIT")
            )
            .map(LedgerEntry::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(debitTotal, creditTotal);
        assertEquals(
            new BigDecimal("1500.00"),
            debitTotal
        );
    }
}