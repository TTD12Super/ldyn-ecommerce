package com.ldyn.catalog.domain;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Parsed, bounded public discovery input. Raw request values never reach SQL fragments. */
public record ProductDiscovery(
        CatalogPage page, String locale, String query,
        Set<String> jewelryTypes, Set<String> species, Set<String> primaryColors,
        Set<String> transparencies, Set<String> treatments, Set<String> jadeClassifications,
        Set<String> origins, BigDecimal innerDiameterMinMm, BigDecimal innerDiameterMaxMm,
        BigDecimal beadDiameterMinMm, BigDecimal beadDiameterMaxMm,
        BigDecimal minPriceVnd, BigDecimal maxPriceVnd, Boolean hasCertificate,
        Set<String> laboratories, Set<String> collections, Set<String> categories, String availability) {

    private static final int MAX_VALUES = 10;
    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final Set<String> ALLOWED = Set.of(
            "page", "size", "sort", "locale", "q", "jewelryType", "species", "primaryColor",
            "transparency", "treatment", "jadeTreatmentClassification", "origin",
            "innerDiameterMinMm", "innerDiameterMaxMm", "beadDiameterMinMm", "beadDiameterMaxMm",
            "minPriceVnd", "maxPriceVnd", "hasCertificate", "laboratory", "collection", "category", "availability");
    private static final Set<String> JEWELRY = Set.of("BANGLE", "BEAD_BRACELET", "RING", "NECKLACE", "OTHER");
    private static final Set<String> TRANSPARENCY = Set.of("TRANSPARENT", "TRANSLUCENT", "OPAQUE");
    private static final Set<String> JADE = Set.of("A", "B", "C", "B+C");

    public static ProductDiscovery parse(Map<String, List<String>> input) {
        input.keySet().forEach(key -> { if (!ALLOWED.contains(key)) throw CatalogFailure.validation("query"); });
        var page = CatalogPage.parse(single(input, "page", "0"), single(input, "size", "20"),
                single(input, "sort", "createdAt,desc"), true);
        String locale = CatalogRules.locale(single(input, "locale", "vi"));
        String query = text(single(input, "q", null), "q", 120, true);
        var result = new ProductDiscovery(page, locale, query,
                values(input, "jewelryType", value -> controlled(value, JEWELRY, "jewelryType")),
                values(input, "species", value -> text(value, "species", 80, false).toLowerCase(Locale.ROOT)),
                values(input, "primaryColor", value -> text(value, "primaryColor", 80, false).toLowerCase(Locale.ROOT)),
                values(input, "transparency", value -> controlled(value, TRANSPARENCY, "transparency")),
                values(input, "treatment", value -> text(value, "treatment", 80, false).toLowerCase(Locale.ROOT)),
                values(input, "jadeTreatmentClassification", value -> controlled(value, JADE, "jadeTreatmentClassification")),
                values(input, "origin", value -> text(value, "origin", 80, false).toLowerCase(Locale.ROOT)),
                decimal(input, "innerDiameterMinMm", true), decimal(input, "innerDiameterMaxMm", true),
                decimal(input, "beadDiameterMinMm", true), decimal(input, "beadDiameterMaxMm", true),
                decimal(input, "minPriceVnd", false), decimal(input, "maxPriceVnd", false),
                bool(input, "hasCertificate"),
                values(input, "laboratory", value -> text(value, "laboratory", 160, false).toLowerCase(Locale.ROOT)),
                values(input, "collection", value -> slug(value, "collection")),
                values(input, "category", value -> slug(value, "category")),
                availability(single(input, "availability", null)));
        range(result.innerDiameterMinMm, result.innerDiameterMaxMm, "innerDiameterMinMm");
        range(result.beadDiameterMinMm, result.beadDiameterMaxMm, "beadDiameterMinMm");
        range(result.minPriceVnd, result.maxPriceVnd, "minPriceVnd");
        return result;
    }

    private static String availability(String value) {
        if (value != null && !Set.of("AVAILABLE", "UNAVAILABLE").contains(value)) throw CatalogFailure.validation("availability");
        return value;
    }

    private static String single(Map<String, List<String>> input, String key, String fallback) {
        List<String> values = input.get(key);
        if (values == null || values.isEmpty()) return fallback;
        if (values.size() != 1) throw CatalogFailure.validation(key);
        return values.getFirst();
    }

    private static Set<String> values(Map<String, List<String>> input, String key, Function<String, String> parser) {
        List<String> raw = input.getOrDefault(key, List.of());
        if (raw.size() > MAX_VALUES) throw CatalogFailure.validation(key);
        var result = new LinkedHashSet<String>();
        raw.forEach(value -> result.add(parser.apply(value)));
        return Set.copyOf(result);
    }

    private static String text(String value, String field, int maxCodePoints, boolean blankIsAbsent) {
        if (value == null) return null;
        String normalized = SPACE.matcher(Normalizer.normalize(value, Normalizer.Form.NFC).trim()).replaceAll(" ");
        if (normalized.isEmpty() && blankIsAbsent) return null;
        if (normalized.isEmpty() || normalized.codePoints().anyMatch(Character::isISOControl)
                || normalized.codePointCount(0, normalized.length()) > maxCodePoints) throw CatalogFailure.validation(field);
        return normalized;
    }

    private static String controlled(String value, Set<String> allowed, String field) {
        String parsed = text(value, field, 80, false);
        if (!allowed.contains(parsed)) throw CatalogFailure.validation(field);
        return parsed;
    }

    private static String slug(String value, String field) {
        String parsed = text(value, field, 160, false);
        if (!SLUG.matcher(parsed).matches()) throw CatalogFailure.validation(field);
        return parsed;
    }

    private static BigDecimal decimal(Map<String, List<String>> input, String field, boolean positive) {
        String value = single(input, field, null);
        if (value == null) return null;
        try {
            BigDecimal parsed = new BigDecimal(value);
            if ((positive && parsed.signum() <= 0) || (!positive && parsed.signum() < 0)
                    || parsed.scale() > (positive ? 3 : 0) || parsed.compareTo(new BigDecimal("1000000000000000")) >= 0) {
                throw CatalogFailure.validation(field);
            }
            return parsed;
        } catch (NumberFormatException exception) { throw CatalogFailure.validation(field); }
    }

    private static Boolean bool(Map<String, List<String>> input, String field) {
        String value = single(input, field, null);
        if (value == null) return null;
        if (value.equals("true")) return true;
        if (value.equals("false")) return false;
        throw CatalogFailure.validation(field);
    }

    private static void range(BigDecimal minimum, BigDecimal maximum, String field) {
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) throw CatalogFailure.validation(field);
    }
}
