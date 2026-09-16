package com.ldyn.gemology.domain;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class GemologyRules {
    public static final Set<String> STONE_EXTENSIONS = Set.of("refractiveIndex", "specificGravity", "birefringence");
    public static final Set<String> JEWELRY_EXTENSIONS = Set.of("pendantLengthMm", "pendantWidthMm", "pendantDepthMm");
    private GemologyRules() { }

    public static String text(String value, String field, int max, boolean normalized) {
        if (value == null) return null;
        String clean = Normalizer.normalize(value, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
        if (clean.isEmpty() || clean.length() > max || clean.chars().anyMatch(Character::isISOControl)
                || clean.contains("<") || clean.contains(">")) throw new GemologyFailure(field);
        return normalized ? clean.toLowerCase(Locale.ROOT) : clean;
    }
    public static BigDecimal measurement(BigDecimal value, String field) {
        if (value != null && (value.signum() <= 0 || value.compareTo(new BigDecimal("1000000000")) >= 0
                || value.stripTrailingZeros().scale() > 3)) throw new GemologyFailure(field);
        return value;
    }
    public static Map<String, BigDecimal> extensions(Map<String, BigDecimal> value, Set<String> allowed) {
        if (value == null) return Map.of();
        if (value.size() > 3 || !allowed.containsAll(value.keySet())) throw new GemologyFailure("additionalAttributes");
        value.forEach((key, number) -> {
            if (number == null || number.signum() <= 0 || number.compareTo(new BigDecimal("1000000")) >= 0
                    || number.stripTrailingZeros().scale() > 6) throw new GemologyFailure("additionalAttributes");
        });
        return Map.copyOf(value);
    }
    public static void absent(String field, Object... values) {
        for (Object value : values) if (value != null) throw new GemologyFailure(field);
    }
}
