package com.shivansh.payment_ledger_service.controller;

import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shivansh.payment_ledger_service.service.PaymentService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.shivansh.payment_ledger_service.dto.CreatePaymentRequest;
import com.shivansh.payment_ledger_service.dto.LedgerEntryResponse;
import com.shivansh.payment_ledger_service.dto.PaymentResponse;
import com.shivansh.payment_ledger_service.entity.LedgerEntryType;
import com.shivansh.payment_ledger_service.entity.PaymentStatus;
import com.shivansh.payment_ledger_service.exception.PaymentNotFoundException;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.List;


import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;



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
    void shouldReturnPaymentById() throws Exception {
        PaymentResponse response = new PaymentResponse(
            123L,
            "PAY-10001",
            new BigDecimal("1500.00"),
            "INR",
            PaymentStatus.COMPLETED,
            Instant.parse("2026-09-04T00:00:00Z")
        );

        when(paymentService.getPaymentById(123L))
            .thenReturn(response);

        mockMvc.perform(
            get("/api/payments/{id}", 123L)
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(123))
            .andExpect(jsonPath("$.idempotencyKey").value("PAY-10001"))
            .andExpect(jsonPath("$.amount").value(1500.00))
            .andExpect(jsonPath("$.currency").value("INR"))
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(paymentService).getPaymentById(123L);
    }

    @Test
    void shouldReturnLedgerEntries() throws Exception {
        List<LedgerEntryResponse> response = List.of(
            new LedgerEntryResponse(
                1L,
                "CUSTOMER_ACCOUNT",
                LedgerEntryType.DEBIT,
                new BigDecimal("1500.00"),
                Instant.parse("2026-09-04T00:00:00Z")
            ),
            new LedgerEntryResponse(
                2L,
                "MERCHANT_ACCOUNT",
                LedgerEntryType.CREDIT,
                new BigDecimal("1500.00"),
                Instant.parse("2026-09-04T00:00:00Z")
            )
        );

        when(paymentService.getLedgerEntries(123L))
            .thenReturn(response);

        mockMvc.perform(
            get("/api/payments/123/ledger")
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].account").value("CUSTOMER_ACCOUNT"))
            .andExpect(jsonPath("$[0].entryType").value("DEBIT"))
            .andExpect(jsonPath("$[0].amount").value(1500.00))
            .andExpect(jsonPath("$[1].id").value(2))
            .andExpect(jsonPath("$[1].account").value("MERCHANT_ACCOUNT"))
            .andExpect(jsonPath("$[1].entryType").value("CREDIT"))
            .andExpect(jsonPath("$[1].amount").value(1500.00));

        verify(paymentService).getLedgerEntries(123L);
    }

    @Test
    void shouldReturnAllPayments() throws Exception {
        List<PaymentResponse> response = List.of(
            new PaymentResponse(
                1L,
                "PAY-10001",
                new BigDecimal("1500.00"),
                "INR",
                PaymentStatus.COMPLETED,
                Instant.parse("2026-09-04T00:00:00Z")
            ),
            new PaymentResponse(
                2L,
                "PAY-10002",
                new BigDecimal("2500.00"),
                "INR",
                PaymentStatus.COMPLETED,
                Instant.parse("2026-09-04T01:00:00Z")
            )
        );

        when(paymentService.getAllPayments())
            .thenReturn(response);

        mockMvc.perform(
            get("/api/payments")
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].idempotencyKey").value("PAY-10001"))
            .andExpect(jsonPath("$[0].amount").value(1500.00))
            .andExpect(jsonPath("$[0].currency").value("INR"))
            .andExpect(jsonPath("$[0].status").value("COMPLETED"))
            .andExpect(jsonPath("$[1].id").value(2))
            .andExpect(jsonPath("$[1].idempotencyKey").value("PAY-10002"))
            .andExpect(jsonPath("$[1].amount").value(2500.00))
            .andExpect(jsonPath("$[1].currency").value("INR"))
            .andExpect(jsonPath("$[1].status").value("COMPLETED"));

        verify(paymentService).getAllPayments();
    }
    @Test
    void shouldReturnNotFoundWhenPaymentDoesNotExist() throws Exception {
        Long paymentId = 999L;

        when(paymentService.getPaymentById(paymentId))
            .thenThrow(new PaymentNotFoundException(paymentId));

        mockMvc.perform(get("/api/payments/{id}", paymentId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("PAYMENT_NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Payment not found: 999"));
    }
    @Test
    void shouldReturnBadRequestWhenPaymentRequestIsInvalid() throws Exception {
        String invalidRequest = """
            {
                "idempotencyKey": "",
                "amount": -100.00,
                "currency": "IN"
            }
            """;

        mockMvc.perform(
            post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest)
        )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.message").value("Request validation failed"))
            .andExpect(jsonPath("$.fieldErrors.idempotencyKey").value("must not be blank"))
            .andExpect(jsonPath("$.fieldErrors.amount").value("must be greater than or equal to 0.01"))
            .andExpect(jsonPath("$.fieldErrors.currency").value("size must be between 3 and 3"));

        verify(paymentService, never()).createPayment(any(CreatePaymentRequest.class));
    }
    @Test
    void shouldReturnBadRequestWhenRequestBodyIsMalformed() throws Exception {
        String malformedRequest = """
            {
                "idempotencyKey": "TEST-123",
                "amount": 1500.00,
                "currency": "INR"
            """;

        mockMvc.perform(
            post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(malformedRequest)
        )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
            .andExpect(jsonPath("$.message").value("Request body could not be parsed"));

        verify(paymentService, never()).createPayment(any(CreatePaymentRequest.class));
    }
    @Test
    void shouldReturnInternalServerErrorWhenUnexpectedExceptionOccurs() throws Exception {
        Long paymentId = 999L;

        when(paymentService.getPaymentById(paymentId))
            .thenThrow(new RuntimeException("Database connection failed"));

        mockMvc.perform(get("/api/payments/{id}", paymentId))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
            .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

}