package com.ldyn.gemology.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ldyn.gemology.domain.*;
import java.math.BigDecimal;

public record JewelryRequest(
        @JsonDeserialize(using = StrictJewelryTypeDeserializer.class) JewelryType jewelryType,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal innerDiameterMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal outerDiameterMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal widthMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal thicknessMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal circumferenceMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal beadDiameterMm,
        @JsonDeserialize(using = StrictIntegerDeserializer.class) Integer beadCount,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal jewelryWeightG,
        Boolean adjustable,
        String material,
        String metalDetails,
        String ringSize,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal necklaceLengthMm,
        @JsonDeserialize(using = ExactAttributesDeserializer.class) JsonNode additionalAttributes) {
    @JsonAnySetter public void unknown(String name, JsonNode value) { throw new GemologyFailure("request"); }
    public JewelryAttributes toDomain() {
        return new JewelryAttributes(jewelryType, innerDiameterMm, outerDiameterMm, widthMm, thicknessMm, circumferenceMm, beadDiameterMm, beadCount, jewelryWeightG, adjustable, material, metalDetails, ringSize, necklaceLengthMm, GemologyRequest.extensions(additionalAttributes));
    }
}
