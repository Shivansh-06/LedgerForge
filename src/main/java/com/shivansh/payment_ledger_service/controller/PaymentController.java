package com.shivansh.payment_ledger_service.controller;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.LedgerEntryResponse;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/payments")

public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
        @Valid @RequestBody CreatePaymentRequest request
    ) {
        PaymentResponse response = paymentService.createPayment(request);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable Long id) {
        PaymentResponse response = paymentService.getPaymentById(id);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/{id}/ledger")
    public ResponseEntity<List<LedgerEntryResponse>> getLedger(
        @PathVariable Long id
    ) {
        List<LedgerEntryResponse> response =
            paymentService.getLedgerEntries(id);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getPayments() {
        List<PaymentResponse> response = paymentService.getAllPayments();

        return ResponseEntity.ok(response);
    }
}