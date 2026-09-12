package com.ldyn.common.web;

import java.util.UUID;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "request_ABC-123", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void acceptsOneSafeBoundedIdAndMakesItAvailableDownstream(String suppliedId) throws Exception {
        request.addHeader(RequestIdFilter.HEADER_NAME, suppliedId);

        filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {
            assertThat(filteredRequest.getAttribute(RequestIdFilter.ATTRIBUTE_NAME)).isEqualTo(suppliedId);
            assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isEqualTo(suppliedId);
            assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isEqualTo(suppliedId);
        });

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void generatesAnIdWhenHeaderIsAbsent() throws Exception {
        filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {});

        assertGeneratedId();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", " leading", "trailing ", "id with spaces", "first,second", "id\r\ninjected", "é",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
    })
    void replacesAnUnsafeOrOverlongHeader(String suppliedId) throws Exception {
        request.addHeader(RequestIdFilter.HEADER_NAME, suppliedId);

        filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {});

        assertGeneratedId();
        assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isNotEqualTo(suppliedId);
    }

    @Test
    void replacesMultipleHeaderValuesEvenWhenIndividuallySafe() throws Exception {
        request.addHeader(RequestIdFilter.HEADER_NAME, "first");
        request.addHeader(RequestIdFilter.HEADER_NAME, "second");

        filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {});

        assertGeneratedId();
    }

    @Test
    void restoresExistingMdcAndPreservesOtherKeys() throws Exception {
        MDC.put(RequestIdFilter.MDC_KEY, "outer-request");
        MDC.put("other", "unchanged");
        request.addHeader(RequestIdFilter.HEADER_NAME, "inner-request");

        filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {
            assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isEqualTo("inner-request");
        });

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isEqualTo("outer-request");
        assertThat(MDC.get("other")).isEqualTo("unchanged");
    }

    @Test
    void clearsMdcAndKeepsResponseIdWhenDownstreamThrows() {
        request.addHeader(RequestIdFilter.HEADER_NAME, "failed-request");

        assertThatThrownBy(() -> filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {
            throw new ServletException("simulated failure");
        })).isInstanceOf(ServletException.class);

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
        assertThat(response.getHeader(RequestIdFilter.HEADER_NAME)).isEqualTo("failed-request");
    }

    @Test
    void restoresExistingMdcWhenDownstreamThrows() {
        MDC.put(RequestIdFilter.MDC_KEY, "outer-request");

        assertThatThrownBy(() -> filter.doFilter(request, response, (filteredRequest, filteredResponse) -> {
            throw new ServletException("simulated failure");
        })).isInstanceOf(ServletException.class);

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isEqualTo("outer-request");
    }

    private void assertGeneratedId() {
        String requestId = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
        assertThat(RequestIdFilter.getRequestId(request)).isEqualTo(requestId);
    }
}
