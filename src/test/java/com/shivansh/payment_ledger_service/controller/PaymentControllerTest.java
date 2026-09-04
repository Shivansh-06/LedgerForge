package com.shivansh.payment_ledger_service.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldAcceptCreatePaymentRequest() throws Exception {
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
        ).andExpect(status().isOk());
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