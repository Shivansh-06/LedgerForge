package com.shivansh.payment_ledger_service.repository;

import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class LedgerEntryRepositoryIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Test
    void shouldSaveAndFindLedgerEntriesByPaymentId() {
        Payment payment = new Payment(
            "LEDGER-REPOSITORY-TEST-" + System.nanoTime(),
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        Payment savedPayment =
            paymentRepository.saveAndFlush(payment);

        LedgerEntry debitEntry = new LedgerEntry(
            savedPayment,
            "CUSTOMER_ACCOUNT",
            LedgerEntryType.DEBIT,
            new BigDecimal("1500.00"),
            savedPayment.getCreatedAt()
        );

        LedgerEntry creditEntry = new LedgerEntry(
            savedPayment,
            "MERCHANT_ACCOUNT",
            LedgerEntryType.CREDIT,
            new BigDecimal("1500.00"),
            savedPayment.getCreatedAt()
        );

        ledgerEntryRepository.save(debitEntry);
        ledgerEntryRepository.save(creditEntry);
        ledgerEntryRepository.flush();

        List<LedgerEntry> entries =
            ledgerEntryRepository.findByPaymentId(
                savedPayment.getId()
            );

        assertEquals(2, entries.size());

        assertNotNull(entries.get(0).getId());
        assertNotNull(entries.get(1).getId());

        assertTrue(
            entries.stream().anyMatch(entry ->
                entry.getAccount().equals("CUSTOMER_ACCOUNT")
                    && entry.getEntryType() == LedgerEntryType.DEBIT
                    && entry.getAmount().compareTo(
                        new BigDecimal("1500.00")
                    ) == 0
            )
        );

        assertTrue(
            entries.stream().anyMatch(entry ->
                entry.getAccount().equals("MERCHANT_ACCOUNT")
                    && entry.getEntryType() == LedgerEntryType.CREDIT
                    && entry.getAmount().compareTo(
                        new BigDecimal("1500.00")
                    ) == 0
            )
        );
    }

    @Test
    void shouldReturnEmptyWhenPaymentHasNoLedgerEntries() {
        Payment payment = new Payment(
            "NO-LEDGER-" + System.nanoTime(),
            new BigDecimal("500.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        Payment savedPayment =
            paymentRepository.saveAndFlush(payment);

        List<LedgerEntry> entries =
            ledgerEntryRepository.findByPaymentId(
                savedPayment.getId()
            );

        assertTrue(entries.isEmpty());
    }
}