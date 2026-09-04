package com.shivansh.payment_ledger_service.repository;

import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest
@Transactional
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void shouldSaveAndFindPaymentByIdempotencyKey() {
        String idempotencyKey = "TEST-PAY-" + UUID.randomUUID();
        Payment payment = new Payment(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.now()
        );

        Payment savedPayment = paymentRepository.save(payment);

        assertNotNull(savedPayment.getId());

        Payment foundPayment = paymentRepository
            .findByIdempotencyKey(idempotencyKey)
            .orElseThrow();

        assertEquals(savedPayment.getId(), foundPayment.getId());
        assertEquals(idempotencyKey, foundPayment.getIdempotencyKey());
        assertEquals(new BigDecimal("1500.00"), foundPayment.getAmount());
        assertEquals("INR", foundPayment.getCurrency());
        assertEquals(PaymentStatus.PENDING, foundPayment.getStatus());
    }
    @Test
    void shouldRejectDuplicateIdempotencyKey() {
        String idempotencyKey = "TEST-DUPLICATE-" + UUID.randomUUID();

        Payment firstPayment = new Payment(
            idempotencyKey,
            new BigDecimal("500.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.now()
        );

        paymentRepository.saveAndFlush(firstPayment);

        Payment duplicatePayment = new Payment(
            idempotencyKey,
            new BigDecimal("750.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.now()
        );

        assertThrows(
            DataIntegrityViolationException.class,
            () -> paymentRepository.saveAndFlush(duplicatePayment)
        );
    }

}