package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PaymentCreationService {

    private final PaymentRepository paymentRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public PaymentCreationService(
        PaymentRepository paymentRepository,
        LedgerEntryRepository ledgerEntryRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public PaymentResponse createNewPayment(CreatePaymentRequest request) {
        Payment payment = new Payment(
            request.idempotencyKey(),
            request.amount(),
            request.currency(),
            PaymentStatus.PENDING,
            Instant.now()
        );

        Payment savedPayment = paymentRepository.save(payment);

        LedgerEntry debitEntry = new LedgerEntry(
            savedPayment,
            "CUSTOMER_ACCOUNT",
            LedgerEntryType.DEBIT,
            savedPayment.getAmount(),
            savedPayment.getCreatedAt()
        );

        LedgerEntry creditEntry = new LedgerEntry(
            savedPayment,
            "MERCHANT_ACCOUNT",
            LedgerEntryType.CREDIT,
            savedPayment.getAmount(),
            savedPayment.getCreatedAt()
        );

        ledgerEntryRepository.save(debitEntry);
        ledgerEntryRepository.save(creditEntry);

        savedPayment.markCompleted();

        return new PaymentResponse(
            savedPayment.getId(),
            savedPayment.getIdempotencyKey(),
            savedPayment.getAmount(),
            savedPayment.getCurrency(),
            savedPayment.getStatus(),
            savedPayment.getCreatedAt()
        );
    }
}