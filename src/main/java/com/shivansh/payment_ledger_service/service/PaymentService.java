package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;

import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;

import java.time.Instant;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public PaymentService(PaymentRepository paymentRepository, LedgerEntryRepository ledgerEntryRepository) {
        this.paymentRepository = paymentRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    public PaymentResponse createPayment(CreatePaymentRequest request) {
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