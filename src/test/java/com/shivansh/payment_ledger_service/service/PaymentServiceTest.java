package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;

import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.verify;

import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void shouldCreateAndSavePayment() {
        CreatePaymentRequest request = new CreatePaymentRequest(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR"
        );

        Payment savedPayment = new Payment(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        when(paymentRepository.save(any(Payment.class)))
            .thenReturn(savedPayment);

        PaymentResponse response = paymentService.createPayment(request);

        ArgumentCaptor<Payment> paymentCaptor =
            ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository).save(paymentCaptor.capture());

        Payment paymentSentToRepository = paymentCaptor.getValue();

        ArgumentCaptor<LedgerEntry> ledgerEntryCaptor =
            ArgumentCaptor.forClass(LedgerEntry.class);

        verify(ledgerEntryRepository, org.mockito.Mockito.times(2))
            .save(ledgerEntryCaptor.capture());

        var ledgerEntries = ledgerEntryCaptor.getAllValues();

        assertEquals(2, ledgerEntries.size());

        assertEquals(
            "CUSTOMER_ACCOUNT",
            ledgerEntries.get(0).getAccount()
        );
        assertEquals(
            LedgerEntryType.DEBIT,
            ledgerEntries.get(0).getEntryType()
        );
        assertEquals(
            new BigDecimal("1500.00"),
            ledgerEntries.get(0).getAmount()
        );

        assertEquals(
            "MERCHANT_ACCOUNT",
            ledgerEntries.get(1).getAccount()
        );
        assertEquals(
            LedgerEntryType.CREDIT,
            ledgerEntries.get(1).getEntryType()
        );
        assertEquals(
            new BigDecimal("1500.00"),
            ledgerEntries.get(1).getAmount()
        );

        assertEquals("PAY-10001", paymentSentToRepository.getIdempotencyKey());
        assertEquals(
            new BigDecimal("1500.00"),
            paymentSentToRepository.getAmount()
        );
        assertEquals("INR", paymentSentToRepository.getCurrency());
        assertEquals(
            PaymentStatus.PENDING,
            paymentSentToRepository.getStatus()
        );

        assertNotNull(response);
        assertEquals("PAY-10001", response.idempotencyKey());
        assertEquals(new BigDecimal("1500.00"), response.amount());
        assertEquals("INR", response.currency());
        assertEquals(PaymentStatus.COMPLETED, response.status());
    }
}