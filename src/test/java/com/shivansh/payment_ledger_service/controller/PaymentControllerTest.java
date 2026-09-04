package com.shivansh.payment_ledger_service.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shivansh.payment_ledger_service.service.PaymentService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PaymentService paymentService;

   @Test
    void shouldCreatePaymentThroughService() throws Exception {
        PaymentResponse response = new PaymentResponse(
            1L,
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.PENDING,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        when(paymentService.createPayment(any())).thenReturn(response);

        mockMvc.perform(
            post("/api/payments")
                .contentType("application/json")
                .content("""
                    {
                        "idempotencyKey": "PAY-10001",
                        "amount": 1500.00,
                        "currency": "INR"
                    }
                    """)
        )
            .andExpect(status().isOk());

        verify(paymentService).createPayment(any());
    }

    @Test
    void shouldMapGetPaymentEndpoint() throws Exception {
        mockMvc.perform(
            get("/api/payments/123")
        ).andExpect(status().isOk());
    }

    @Test
    void shouldMapGetLedgerEndpoint() throws Exception {
        mockMvc.perform(
            get("/api/payments/123/ledger")
        ).andExpect(status().isOk());
    }

    @Test
    void shouldMapGetPaymentsEndpoint() throws Exception {
        mockMvc.perform(
            get("/api/payments")
        ).andExpect(status().isOk());
    }
}