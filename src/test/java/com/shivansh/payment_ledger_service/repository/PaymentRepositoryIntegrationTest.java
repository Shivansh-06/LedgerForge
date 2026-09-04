package com.shivansh.payment_ledger_service.repository;

import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class PaymentRepositoryIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void shouldSaveAndFindPaymentByIdempotencyKey() {
        String idempotencyKey =
            "REPOSITORY-TEST-" + System.nanoTime();

        Payment payment = new Payment(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        Payment savedPayment =
            paymentRepository.saveAndFlush(payment);

        assertNotNull(savedPayment.getId());

        Payment foundPayment =
            paymentRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow();

        assertEquals(
            savedPayment.getId(),
            foundPayment.getId()
        );

        assertEquals(
            idempotencyKey,
            foundPayment.getIdempotencyKey()
        );

        assertEquals(
            new BigDecimal("1500.00"),
            foundPayment.getAmount()
        );

        assertEquals(
            "INR",
            foundPayment.getCurrency()
        );

        assertEquals(
            PaymentStatus.COMPLETED,
            foundPayment.getStatus()
        );
    }

    @Test
    void shouldReturnEmptyWhenIdempotencyKeyDoesNotExist() {
        String idempotencyKey =
            "DOES-NOT-EXIST-" + System.nanoTime();

        assertTrue(
            paymentRepository
                .findByIdempotencyKey(idempotencyKey)
                .isEmpty()
        );
    }
}