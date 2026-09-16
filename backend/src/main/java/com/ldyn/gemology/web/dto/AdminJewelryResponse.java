package com.ldyn.gemology.web.dto;

import com.ldyn.gemology.domain.JewelryAttributes;
import com.ldyn.gemology.domain.JewelryType;
import java.math.BigDecimal;
import java.util.Map;

public record AdminJewelryResponse(
        JewelryType jewelryType,
        BigDecimal innerDiameterMm,
        BigDecimal outerDiameterMm,
        BigDecimal widthMm,
        BigDecimal thicknessMm,
        BigDecimal circumferenceMm,
        BigDecimal beadDiameterMm,
        Integer beadCount,
        BigDecimal jewelryWeightG,
        Boolean adjustable,
        String material,
        String metalDetails,
        String ringSize,
        BigDecimal necklaceLengthMm,
        Map<String, BigDecimal> additionalAttributes) {
    public static AdminJewelryResponse from(JewelryAttributes value) {
        if (value == null) return null;
        return new AdminJewelryResponse(value.jewelryType(), value.innerDiameterMm(), value.outerDiameterMm(), value.widthMm(), value.thicknessMm(), value.circumferenceMm(), value.beadDiameterMm(), value.beadCount(), value.jewelryWeightG(), value.adjustable(), value.material(), value.metalDetails(), value.ringSize(), value.necklaceLengthMm(), value.additionalAttributes());
    }
}
