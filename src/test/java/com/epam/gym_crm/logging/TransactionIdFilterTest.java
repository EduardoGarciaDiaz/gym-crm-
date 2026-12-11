package com.epam.gym_crm.logging;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionIdFilterTest {

    private final TransactionIdFilter filter = new TransactionIdFilter();

    private String runAndCaptureMdc(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
        AtomicReference<String> seenInside = new AtomicReference<>();
        FilterChain chain = (req, res) -> seenInside.set(MDC.get(TransactionIdFilter.MDC_KEY));
        filter.doFilter(request, response, chain);
        return seenInside.get();
    }

    @Test
    void generatesTransactionId_putsItInMdcAndReturnsItInHeader() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        String inside = runAndCaptureMdc(new MockHttpServletRequest("GET", "/api/v1/trainees/x"), response);

        assertThat(inside).isNotBlank();
        assertThat(response.getHeader(TransactionIdFilter.HEADER)).isEqualTo(inside);
    }

    @Test
    void clearsMdcAfterTheRequest() throws Exception {
        runAndCaptureMdc(new MockHttpServletRequest("GET", "/x"), new MockHttpServletResponse());

        assertThat(MDC.get(TransactionIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void reusesIncomingTransactionId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader(TransactionIdFilter.HEADER, "abc-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        String inside = runAndCaptureMdc(request, response);

        assertThat(inside).isEqualTo("abc-123");
        assertThat(response.getHeader(TransactionIdFilter.HEADER)).isEqualTo("abc-123");
    }

    @Test
    void replacesUnsafeIncomingTransactionId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader(TransactionIdFilter.HEADER, "bad id with spaces");

        String inside = runAndCaptureMdc(request, new MockHttpServletResponse());

        assertThat(inside).isNotEqualTo("bad id with spaces").matches("[A-Za-z0-9._-]+");
    }

    @Test
    void differentRequestsGetDifferentIds() throws Exception {
        String first = runAndCaptureMdc(new MockHttpServletRequest("GET", "/x"), new MockHttpServletResponse());
        String second = runAndCaptureMdc(new MockHttpServletRequest("GET", "/x"), new MockHttpServletResponse());

        assertThat(first).isNotEqualTo(second);
    }
}
