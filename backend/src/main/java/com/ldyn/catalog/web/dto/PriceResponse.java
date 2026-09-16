package com.ldyn.catalog.web.dto;

import java.math.BigDecimal;

public record PriceResponse(BigDecimal amount, String currency) {
    public static PriceResponse vnd(BigDecimal amount) { return new PriceResponse(amount, "VND"); }
}
