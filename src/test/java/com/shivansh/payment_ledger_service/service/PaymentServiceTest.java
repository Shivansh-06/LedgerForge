package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentCreationService paymentCreationService;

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

        PaymentResponse expectedResponse = new PaymentResponse(
            savedPayment.getId(),
            savedPayment.getIdempotencyKey(),
            savedPayment.getAmount(),
            savedPayment.getCurrency(),
            savedPayment.getStatus(),
            savedPayment.getCreatedAt()
        );

        when(paymentRepository.findByIdempotencyKey("PAY-10001"))
            .thenReturn(Optional.empty());

        when(paymentCreationService.createNewPayment(request))
            .thenReturn(expectedResponse);

        PaymentResponse response = paymentService.createPayment(request);

        verify(paymentRepository).findByIdempotencyKey("PAY-10001");
        verify(paymentCreationService).createNewPayment(request);

        assertNotNull(response);
        assertEquals("PAY-10001", response.idempotencyKey());
        assertEquals(new BigDecimal("1500.00"), response.amount());
        assertEquals("INR", response.currency());
        assertEquals(PaymentStatus.COMPLETED, response.status());
    }

    @Test
    void shouldReturnExistingPaymentForSameIdempotencyKey() {
        String idempotencyKey = "PAY-IDEMPOTENT-10001";

        Payment existingPayment = new Payment(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        CreatePaymentRequest request = new CreatePaymentRequest(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR"
        );

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
            .thenReturn(Optional.of(existingPayment));

        PaymentResponse firstResponse = paymentService.createPayment(request);
        PaymentResponse secondResponse = paymentService.createPayment(request);

        assertEquals(
            firstResponse.id(),
            secondResponse.id()
        );

        assertEquals(
            idempotencyKey,
            secondResponse.idempotencyKey()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            secondResponse.amount()
        );

        assertEquals(
            PaymentStatus.COMPLETED,
            secondResponse.status()
        );

        verify(paymentRepository, times(2))
            .findByIdempotencyKey(idempotencyKey);

        verify(paymentCreationService, never())
            .createNewPayment(any(CreatePaymentRequest.class));
    }
}