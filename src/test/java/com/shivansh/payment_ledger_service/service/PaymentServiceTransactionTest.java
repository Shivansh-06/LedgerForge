package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
class PaymentServiceTransactionTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @MockitoSpyBean
    private LedgerEntryRepository ledgerEntryRepositorySpy;

    @Test
    void shouldRollbackPaymentAndLedgerEntriesWhenLedgerSaveFails() {
        String idempotencyKey = "ROLLBACK-" + System.nanoTime();

        long ledgerEntryCountBefore =
            ledgerEntryRepository.count();

        AtomicInteger saveCallCount = new AtomicInteger();

        doAnswer(invocation -> {
            if (saveCallCount.incrementAndGet() == 2) {
                throw new RuntimeException("Simulated ledger failure");
            }

            return invocation.callRealMethod();
        }).when(ledgerEntryRepositorySpy).save(any(LedgerEntry.class));

        CreatePaymentRequest request = new CreatePaymentRequest(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR"
        );

        assertThrows(
            RuntimeException.class,
            () -> paymentService.createPayment(request)
        );

        assertTrue(
            paymentRepository.findByIdempotencyKey(idempotencyKey).isEmpty()
        );

        assertEquals(
            ledgerEntryCountBefore,
            ledgerEntryRepository.count()
        );
    }
}

