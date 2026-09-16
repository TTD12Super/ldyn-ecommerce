package com.ldyn.gemology.domain;

import java.math.BigDecimal;
import java.util.Map;

public record GemologicalProfile(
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
    public GemologicalProfile {
        stoneWeightCt = GemologyRules.measurement(stoneWeightCt, "stoneWeightCt");
        lengthMm = GemologyRules.measurement(lengthMm, "lengthMm");
        widthMm = GemologyRules.measurement(widthMm, "widthMm");
        depthMm = GemologyRules.measurement(depthMm, "depthMm");
        species = GemologyRules.text(species, "species", 80, true);
        variety = GemologyRules.text(variety, "variety", 80, true);
        primaryColor = GemologyRules.text(primaryColor, "primaryColor", 80, true);
        colorDistribution = GemologyRules.text(colorDistribution, "colorDistribution", 80, true);
        shape = GemologyRules.text(shape, "shape", 80, true);
        cut = GemologyRules.text(cut, "cut", 80, true);
        origin = GemologyRules.text(origin, "origin", 80, true);
        treatment = GemologyRules.text(treatment, "treatment", 80, true);
        comments = GemologyRules.text(comments, "comments", 1000, false);
        if ("fei cui".equals(species) || "fei-cui".equals(species)) species = "jadeite";
        if (transparency != null && !java.util.Set.of("TRANSPARENT", "TRANSLUCENT", "OPAQUE").contains(transparency))
            throw new GemologyFailure("transparency");
        if (jadeTreatmentClassification != null && (!java.util.Set.of("A", "B", "C", "B+C").contains(jadeTreatmentClassification)
                || !"jadeite".equals(species))) throw new GemologyFailure("jadeTreatmentClassification");
        additionalAttributes = GemologyRules.extensions(additionalAttributes, GemologyRules.STONE_EXTENSIONS);
    }
}
