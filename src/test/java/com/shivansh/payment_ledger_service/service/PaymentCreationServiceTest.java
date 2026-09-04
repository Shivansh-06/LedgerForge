package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentCreationServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @InjectMocks
    private PaymentCreationService paymentCreationService;

    @Test
    void shouldCreateCompletedPaymentWithBalancedLedgerEntries() {
        CreatePaymentRequest request = new CreatePaymentRequest(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR"
        );

        Payment savedPayment = new Payment(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        when(paymentRepository.save(any(Payment.class)))
            .thenReturn(savedPayment);

        when(ledgerEntryRepository.save(any(LedgerEntry.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response =
            paymentCreationService.createNewPayment(request);

        assertNotNull(response);

        assertEquals(
            "PAY-10001",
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
            PaymentStatus.COMPLETED,
            response.status()
        );

        verify(paymentRepository).save(any(Payment.class));

        ArgumentCaptor<LedgerEntry> ledgerEntryCaptor =
            ArgumentCaptor.forClass(LedgerEntry.class);

        verify(ledgerEntryRepository, times(2))
            .save(ledgerEntryCaptor.capture());

        List<LedgerEntry> ledgerEntries =
            ledgerEntryCaptor.getAllValues();

        assertEquals(2, ledgerEntries.size());

        LedgerEntry debitEntry = ledgerEntries.get(0);
        LedgerEntry creditEntry = ledgerEntries.get(1);

        assertEquals(
            "CUSTOMER_ACCOUNT",
            debitEntry.getAccount()
        );

        assertEquals(
            LedgerEntryType.DEBIT,
            debitEntry.getEntryType()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            debitEntry.getAmount()
        );

        assertEquals(
            "MERCHANT_ACCOUNT",
            creditEntry.getAccount()
        );

        assertEquals(
            LedgerEntryType.CREDIT,
            creditEntry.getEntryType()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            creditEntry.getAmount()
        );

        assertEquals(
            debitEntry.getAmount(),
            creditEntry.getAmount()
        );

        assertEquals(
            debitEntry.getPayment(),
            creditEntry.getPayment()
        );
    }
}