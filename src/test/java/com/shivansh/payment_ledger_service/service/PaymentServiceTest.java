package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.LedgerEntryResponse;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.exception.PaymentNotFoundException;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private MeterRegistry meterRegistry;

    @Mock
    private Counter counter;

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

        when(meterRegistry.counter(anyString()))
            .thenReturn(counter);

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

        when(meterRegistry.counter(anyString()))
            .thenReturn(counter);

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

    @Test
    void shouldThrowPaymentNotFoundExceptionWhenPaymentDoesNotExist() {
        Long paymentId = 999L;

        when(paymentRepository.findById(paymentId))
            .thenReturn(Optional.empty());

        assertThrows(
            PaymentNotFoundException.class,
            () -> paymentService.getPaymentById(paymentId)
        );

        verify(paymentRepository).findById(paymentId);
    }

    @Test
    void shouldReturnLedgerEntriesForPayment() {
        Long paymentId = 123L;

        Payment payment = new Payment(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        LedgerEntry debitEntry = new LedgerEntry(
            payment,
            "CUSTOMER_ACCOUNT",
            LedgerEntryType.DEBIT,
            new BigDecimal("1500.00"),
            Instant.parse("2026-09-04T00:00:00Z")
        );

        LedgerEntry creditEntry = new LedgerEntry(
            payment,
            "MERCHANT_ACCOUNT",
            LedgerEntryType.CREDIT,
            new BigDecimal("1500.00"),
            Instant.parse("2026-09-04T00:00:00Z")
        );

        when(paymentRepository.findById(paymentId))
            .thenReturn(Optional.of(payment));

        when(ledgerEntryRepository.findByPaymentId(paymentId))
            .thenReturn(List.of(debitEntry, creditEntry));

        List<LedgerEntryResponse> response =
            paymentService.getLedgerEntries(paymentId);

        assertEquals(2, response.size());

        assertEquals(
            "CUSTOMER_ACCOUNT",
            response.get(0).account()
        );

        assertEquals(
            LedgerEntryType.DEBIT,
            response.get(0).entryType()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            response.get(0).amount()
        );

        assertEquals(
            "MERCHANT_ACCOUNT",
            response.get(1).account()
        );

        assertEquals(
            LedgerEntryType.CREDIT,
            response.get(1).entryType()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            response.get(1).amount()
        );

        verify(paymentRepository).findById(paymentId);
        verify(ledgerEntryRepository).findByPaymentId(paymentId);
    }

    @Test
    void shouldThrowPaymentNotFoundExceptionWhenLedgerPaymentDoesNotExist() {
        Long paymentId = 999L;

        when(paymentRepository.findById(paymentId))
            .thenReturn(Optional.empty());

        assertThrows(
            PaymentNotFoundException.class,
            () -> paymentService.getLedgerEntries(paymentId)
        );

        verify(paymentRepository).findById(paymentId);

        verify(ledgerEntryRepository, never())
            .findByPaymentId(paymentId);
    }

    @Test
    void shouldReturnAllPayments() {
        Payment firstPayment = new Payment(
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        Payment secondPayment = new Payment(
            "PAY-10002",
            new BigDecimal("2500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T01:00:00Z")
        );

        when(paymentRepository.findAll())
            .thenReturn(List.of(firstPayment, secondPayment));

        List<PaymentResponse> response =
            paymentService.getAllPayments();

        assertEquals(2, response.size());

        assertEquals(
            "PAY-10001",
            response.get(0).idempotencyKey()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            response.get(0).amount()
        );

        assertEquals(
            "PAY-10002",
            response.get(1).idempotencyKey()
        );

        assertEquals(
            new BigDecimal("2500.00"),
            response.get(1).amount()
        );

        verify(paymentRepository).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoPaymentsExist() {
        when(paymentRepository.findAll())
            .thenReturn(List.of());

        List<PaymentResponse> response =
            paymentService.getAllPayments();

        assertTrue(response.isEmpty());

        verify(paymentRepository).findAll();
    }

    @Test
    void shouldReturnOriginalPaymentWhenSameIdempotencyKeyHasDifferentRequestData() {
        String idempotencyKey = "PAY-IDEMPOTENT-DIFFERENT-DATA";

        Payment existingPayment = new Payment(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        CreatePaymentRequest differentRequest = new CreatePaymentRequest(
            idempotencyKey,
            new BigDecimal("9999.00"),
            "USD"
        );

        when(paymentRepository.findByIdempotencyKey(idempotencyKey))
            .thenReturn(Optional.of(existingPayment));

        when(meterRegistry.counter(anyString()))
            .thenReturn(counter);

        PaymentResponse response =
            paymentService.createPayment(differentRequest);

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

        verify(paymentRepository)
            .findByIdempotencyKey(idempotencyKey);

        verify(paymentCreationService, never())
            .createNewPayment(any(CreatePaymentRequest.class));
    }
    @Test
    void shouldPropagateDatabaseFailureWhenCreatingPayment() {
        CreatePaymentRequest request = new CreatePaymentRequest(
            "DB-FAILURE-TEST",
            new BigDecimal("1500.00"),
            "INR"
        );

        when(paymentRepository.findByIdempotencyKey("DB-FAILURE-TEST"))
            .thenReturn(Optional.empty());

        when(paymentCreationService.createNewPayment(request))
            .thenThrow(new DataAccessResourceFailureException(
                "Database unavailable"
            ));

        assertThrows(
            DataAccessResourceFailureException.class,
            () -> paymentService.createPayment(request)
        );

        verify(paymentCreationService).createNewPayment(request);
        verify(meterRegistry, never()).counter("ledgerforge.payments.created");
    }
}