package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentCreationService paymentCreationService;

    public PaymentService(
        PaymentRepository paymentRepository,
        PaymentCreationService paymentCreationService
    ) {
        this.paymentRepository = paymentRepository;
        this.paymentCreationService = paymentCreationService;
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