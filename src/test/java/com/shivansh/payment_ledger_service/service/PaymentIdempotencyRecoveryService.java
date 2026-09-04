package com.shivansh.payment_ledger_service.service;

import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.Payment;
import com.shivansh.payment_ledger_service.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentIdempotencyRecoveryService {

    private final PaymentRepository paymentRepository;

    public PaymentIdempotencyRecoveryService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentResponse findExistingPayment(String idempotencyKey) {
        Payment payment = paymentRepository
            .findByIdempotencyKey(idempotencyKey)
            .orElseThrow();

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