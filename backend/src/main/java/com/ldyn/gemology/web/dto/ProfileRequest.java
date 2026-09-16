package com.ldyn.gemology.web.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.ldyn.gemology.domain.*;
import java.math.BigDecimal;

public record ProfileRequest(
        String species,
        String variety,
        String primaryColor,
        String colorDistribution,
        String transparency,
        String shape,
        String cut,
        String origin,
        String treatment,
        String jadeTreatmentClassification,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal stoneWeightCt,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal lengthMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal widthMm,
        @JsonDeserialize(using = StrictDecimalDeserializer.class) BigDecimal depthMm,
        String comments,
        @JsonDeserialize(using = ExactAttributesDeserializer.class) JsonNode additionalAttributes) {
    @JsonAnySetter public void unknown(String name, JsonNode value) { throw new GemologyFailure("request"); }
    public GemologicalProfile toDomain() {
        return new GemologicalProfile(species, variety, primaryColor, colorDistribution, transparency, shape, cut, origin, treatment, jadeTreatmentClassification, stoneWeightCt, lengthMm, widthMm, depthMm, comments, GemologyRequest.extensions(additionalAttributes));
    }
}
