package com.ldyn.gemology.web.dto;

import com.ldyn.gemology.domain.GemologicalProfile;
import java.math.BigDecimal;
import java.util.Map;

public record AdminProfileResponse(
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
        BigDecimal stoneWeightCt,
        BigDecimal lengthMm,
        BigDecimal widthMm,
        BigDecimal depthMm,
        String comments,
        Map<String, BigDecimal> additionalAttributes) {
    public static AdminProfileResponse from(GemologicalProfile value) {
        if (value == null) return null;
        return new AdminProfileResponse(value.species(), value.variety(), value.primaryColor(), value.colorDistribution(), value.transparency(), value.shape(), value.cut(), value.origin(), value.treatment(), value.jadeTreatmentClassification(), value.stoneWeightCt(), value.lengthMm(), value.widthMm(), value.depthMm(), value.comments(), value.additionalAttributes());
    }
}
