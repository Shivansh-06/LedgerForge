package com.shivansh.payment_ledger_service.repository;

import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class PaymentIdempotencyConstraintTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    @Transactional
    void shouldRejectDuplicateIdempotencyKey() {
        String idempotencyKey = "RACE-" + System.nanoTime();

        Payment firstPayment = new Payment(
            idempotencyKey,
            new BigDecimal("1000.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.now()
        );

        paymentRepository.saveAndFlush(firstPayment);

        Payment secondPayment = new Payment(
            idempotencyKey,
            new BigDecimal("1000.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.now()
        );

        assertThrows(
            DataIntegrityViolationException.class,
            () -> paymentRepository.saveAndFlush(secondPayment)
        );
    }
}