package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.dto.LedgerEntryResponse;
import com.shivansh.payment_ledger_service.repository.LedgerEntryRepository;

import java.util.List;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import com.shivansh.payment_ledger_service.exception.PaymentNotFoundException;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentCreationService paymentCreationService;
    private final LedgerEntryRepository ledgerEntryRepository;

    public PaymentService(
        PaymentRepository paymentRepository,
        PaymentCreationService paymentCreationService,
        LedgerEntryRepository ledgerEntryRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.paymentCreationService = paymentCreationService;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    public PaymentResponse createPayment(CreatePaymentRequest request) {
        Payment existingPayment = paymentRepository
            .findByIdempotencyKey(request.idempotencyKey())
            .orElse(null);

        if (existingPayment != null) {
            return toPaymentResponse(existingPayment);
        }

        try {
            return paymentCreationService.createNewPayment(request);
        } catch (DataIntegrityViolationException exception) {
            Payment concurrentPayment = paymentRepository
                .findByIdempotencyKey(request.idempotencyKey())
                .orElseThrow();

            return toPaymentResponse(concurrentPayment);
        }
    }
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
            .orElseThrow(() -> new PaymentNotFoundException(id));

        return toPaymentResponse(payment);
    }
    public List<LedgerEntryResponse> getLedgerEntries(Long paymentId) {
        paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentNotFoundException(paymentId));

        return ledgerEntryRepository.findByPaymentId(paymentId)
            .stream()
            .map(entry -> new LedgerEntryResponse(
                entry.getId(),
                entry.getAccount(),
                entry.getEntryType(),
                entry.getAmount(),
                entry.getCreatedAt()
            ))
            .toList();
    }
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll()
            .stream()
            .map(this::toPaymentResponse)
            .toList();
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(
            payment.getId(),
            payment.getIdempotencyKey(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getCreatedAt()
        );
    }
}