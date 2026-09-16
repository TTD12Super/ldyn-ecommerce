package com.ldyn.gemology.web.dto;

import com.ldyn.gemology.domain.JewelryAttributes;
import com.ldyn.gemology.domain.JewelryType;
import java.math.BigDecimal;

public record PublicJewelryResponse(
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
        BigDecimal necklaceLengthMm) {
    public static PublicJewelryResponse from(JewelryAttributes value) {
        if (value == null) return null;
        return new PublicJewelryResponse(value.jewelryType(), value.innerDiameterMm(), value.outerDiameterMm(), value.widthMm(), value.thicknessMm(), value.circumferenceMm(), value.beadDiameterMm(), value.beadCount(), value.jewelryWeightG(), value.adjustable(), value.material(), value.metalDetails(), value.ringSize(), value.necklaceLengthMm());
    }
}
