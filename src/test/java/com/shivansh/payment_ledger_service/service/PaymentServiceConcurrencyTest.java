package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class PaymentServiceConcurrencyTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Test
    void shouldCreateOnlyOnePaymentForConcurrentRequests() throws Exception {
        String idempotencyKey = "CONCURRENT-" + System.nanoTime();

        CreatePaymentRequest request = new CreatePaymentRequest(
            idempotencyKey,
            new BigDecimal("1500.00"),
            "INR"
        );

        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<PaymentResponse> firstRequest = executor.submit(() -> {
                startLatch.await();
                return paymentService.createPayment(request);
            });

            Future<PaymentResponse> secondRequest = executor.submit(() -> {
                startLatch.await();
                return paymentService.createPayment(request);
            });

            startLatch.countDown();

            PaymentResponse firstResponse = firstRequest.get();
            PaymentResponse secondResponse = secondRequest.get();

            assertEquals(
                firstResponse.id(),
                secondResponse.id()
            );

            List<com.shivansh.payment_ledger_service.entity.Payment> payments =
                paymentRepository.findAll()
                    .stream()
                    .filter(payment ->
                        idempotencyKey.equals(payment.getIdempotencyKey())
                    )
                    .toList();

            assertEquals(1, payments.size());

            Long paymentId = payments.get(0).getId();

            List<LedgerEntry> ledgerEntries =
                ledgerEntryRepository.findByPaymentId(paymentId);

            assertEquals(2, ledgerEntries.size());
        } finally {
            executor.shutdown();
        }
    }
}