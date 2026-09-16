package com.ldyn.gemology.domain;

import java.math.BigDecimal;
import java.util.Map;

public record JewelryAttributes(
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
    public JewelryAttributes {
        innerDiameterMm = GemologyRules.measurement(innerDiameterMm, "innerDiameterMm");
        outerDiameterMm = GemologyRules.measurement(outerDiameterMm, "outerDiameterMm");
        widthMm = GemologyRules.measurement(widthMm, "widthMm");
        thicknessMm = GemologyRules.measurement(thicknessMm, "thicknessMm");
        circumferenceMm = GemologyRules.measurement(circumferenceMm, "circumferenceMm");
        beadDiameterMm = GemologyRules.measurement(beadDiameterMm, "beadDiameterMm");
        jewelryWeightG = GemologyRules.measurement(jewelryWeightG, "jewelryWeightG");
        necklaceLengthMm = GemologyRules.measurement(necklaceLengthMm, "necklaceLengthMm");
        material = GemologyRules.text(material, "material", 80, true);
        metalDetails = GemologyRules.text(metalDetails, "metalDetails", 240, false);
        ringSize = GemologyRules.text(ringSize, "ringSize", 80, false);
        if (jewelryType == null) throw new GemologyFailure("jewelryType");
        if (beadCount != null && beadCount <= 0) throw new GemologyFailure("beadCount");
        if (jewelryType != JewelryType.BANGLE) GemologyRules.absent("innerDiameterMm/outerDiameterMm", innerDiameterMm, outerDiameterMm);
        if (jewelryType != JewelryType.BANGLE && jewelryType != JewelryType.RING)
            GemologyRules.absent("widthMm/thicknessMm", widthMm, thicknessMm);
        if (jewelryType != JewelryType.BEAD_BRACELET)
            GemologyRules.absent("circumferenceMm/beadDiameterMm/beadCount", circumferenceMm, beadDiameterMm, beadCount);
        if (jewelryType != JewelryType.RING) GemologyRules.absent("ringSize", ringSize);
        if (jewelryType != JewelryType.NECKLACE) GemologyRules.absent("necklaceLengthMm", necklaceLengthMm);
        if (innerDiameterMm != null && outerDiameterMm != null && outerDiameterMm.compareTo(innerDiameterMm) <= 0)
            throw new GemologyFailure("outerDiameterMm");
        additionalAttributes = GemologyRules.extensions(additionalAttributes, GemologyRules.JEWELRY_EXTENSIONS);
    }
}
