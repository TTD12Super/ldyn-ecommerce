package com.ldyn.gemology.web.dto;

import com.ldyn.gemology.domain.GemologicalProfile;
import java.math.BigDecimal;

public record PublicProfileResponse(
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
        BigDecimal depthMm) {
    public static PublicProfileResponse from(GemologicalProfile value) {
        if (value == null) return null;
        return new PublicProfileResponse(value.species(), value.variety(), value.primaryColor(), value.colorDistribution(), value.transparency(), value.shape(), value.cut(), value.origin(), value.treatment(), value.jadeTreatmentClassification(), value.stoneWeightCt(), value.lengthMm(), value.widthMm(), value.depthMm());
    }
}
