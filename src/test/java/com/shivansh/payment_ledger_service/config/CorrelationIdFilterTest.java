package com.shivansh.payment_ledger_service.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void shouldPreserveExistingCorrelationId() throws Exception {
        MockHttpServletRequest request =
            new MockHttpServletRequest("GET", "/api/payments/20314");
        MockHttpServletResponse response =
            new MockHttpServletResponse();

        request.addHeader("X-Correlation-ID", "TEST-CORRELATION-123");

        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertEquals(
            "TEST-CORRELATION-123",
            response.getHeader("X-Correlation-ID")
        );

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldGenerateCorrelationIdWhenHeaderIsMissing() throws Exception {
        MockHttpServletRequest request =
            new MockHttpServletRequest("GET", "/api/payments/20314");
        MockHttpServletResponse response =
            new MockHttpServletResponse();

        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        String correlationId =
            response.getHeader("X-Correlation-ID");

        assertNotNull(correlationId);
        assertDoesNotThrow(() -> UUID.fromString(correlationId));

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRemoveCorrelationIdFromMdcAfterRequest() throws Exception {
        MockHttpServletRequest request =
            new MockHttpServletRequest("GET", "/api/payments/20314");
        MockHttpServletResponse response =
            new MockHttpServletResponse();

        request.addHeader("X-Correlation-ID", "MDC-TEST-123");

        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertNull(org.slf4j.MDC.get("correlationId"));

        verify(filterChain).doFilter(request, response);
    }
}