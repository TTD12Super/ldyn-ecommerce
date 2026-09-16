package com.ldyn.gemology.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.gemology.domain.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record GemologyRequest(ProfileRequest gemology, JewelryRequest jewelry) {
    @JsonAnySetter public void unknown(String name, JsonNode value) { throw new GemologyFailure("request"); }
    public ProductGemology toDomain() {
        return new ProductGemology(gemology == null ? null : gemology.toDomain(), jewelry == null ? null : jewelry.toDomain());
    }
    static Map<String, BigDecimal> extensions(JsonNode value) {
        if (value == null || value.isNull()) return Map.of();
        if (!value.isObject() || value.size() > 3 || value.toString().length() > 1024)
            throw new GemologyFailure("additionalAttributes");
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        value.fields().forEachRemaining(entry -> {
            if (!entry.getValue().isNumber()) throw new GemologyFailure("additionalAttributes");
            result.put(entry.getKey(), entry.getValue().decimalValue());
        });
        return result;
    }
}
