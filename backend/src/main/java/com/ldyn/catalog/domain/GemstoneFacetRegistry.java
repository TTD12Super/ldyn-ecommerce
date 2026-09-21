package com.ldyn.catalog.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Single backend vocabulary for customer-facing gemstone discovery values. */
public final class GemstoneFacetRegistry {
    public record Option(String code, String vi, String en) {
        public String label(String locale) { return "en".equals(locale) ? en : vi; }
    }

    private static final EnumMap<GemstoneType, EnumMap<GemstoneFacetKey, List<Option>>> VALUES = new EnumMap<>(GemstoneType.class);
    static {
        add(GemstoneType.JADEITE, GemstoneFacetKey.GRADE,
                o("DAU", "Dầu", "Oil-type"), o("NEP", "Nếp", "Glutinous"), o("NEP_MIN", "Nếp mịn", "Fine Glutinous"),
                o("NEP_HOA", "Nếp hóa", "Transitional Glutinous"), o("NEP_BANG", "Nếp băng", "Icy Glutinous"),
                o("BANG", "Băng", "Ice"), o("CAO_BANG", "Cao băng", "High Ice"), o("THUY_TINH", "Thủy tinh", "Glass"));
        add(GemstoneType.JADEITE, GemstoneFacetKey.COLOR,
                o("GREEN", "Xanh lục", "Green"), o("IMPERIAL_GREEN", "Đế vương lục", "Imperial green"), o("YANG_GREEN", "Dương lục", "Yang green"),
                o("APPLE_GREEN", "Táo lục", "Apple green"), o("OIL_GREEN", "Du thanh", "Oil green"), o("BLUE_GREEN", "Lam lục", "Blue green"),
                o("LAVENDER", "Lavender", "Lavender"), o("VIOLET", "Tử la lan", "Violet"), o("WHITE", "Bạch", "White"),
                o("MOONLIGHT_WHITE", "Bạch nguyệt quang", "Moonlight white"), o("YELLOW_FEI", "Hoàng phỉ", "Yellow fei"),
                o("RED_FEI", "Hồng phỉ", "Red fei"), o("BLACK", "Hắc", "Black"), o("BLUE", "Lam", "Blue"),
                o("FLOATING_FLOWER", "Phiêu hoa", "Floating flower"), o("GREEN_FLOATING_FLOWER", "Lục phiêu hoa", "Green floating flower"),
                o("BLUE_FLOATING_FLOWER", "Lam phiêu hoa", "Blue floating flower"));
        add(GemstoneType.JADEITE, GemstoneFacetKey.ORIGIN, o("MYANMAR", "Myanmar", "Myanmar"), o("GUATEMALA", "Guatemala", "Guatemala"));
        add(GemstoneType.JADEITE, GemstoneFacetKey.TREATMENT, o("A", "Loại A", "Type A"), o("B", "Loại B", "Type B"),
                o("C", "Loại C", "Type C"), o("B_PLUS_C", "Loại B+C", "Type B+C"));

        add(GemstoneType.RUBY, GemstoneFacetKey.COLOR, o("RED", "Đỏ", "Red"), o("PINKISH_RED", "Đỏ hồng", "Pinkish red"),
                o("PURPLISH_RED", "Đỏ tím", "Purplish red"), o("ORANGISH_RED", "Đỏ cam", "Orangish red"), o("DEEP_RED", "Đỏ đậm", "Deep red"), o("VIVID_RED", "Đỏ tươi", "Vivid red"));
        add(GemstoneType.RUBY, GemstoneFacetKey.ORIGIN, o("MYANMAR", "Myanmar", "Myanmar"), o("MOZAMBIQUE", "Mozambique", "Mozambique"),
                o("SRI_LANKA", "Sri Lanka", "Sri Lanka"), o("VIETNAM", "Việt Nam", "Vietnam"), o("THAILAND", "Thái Lan", "Thailand"));
        add(GemstoneType.RUBY, GemstoneFacetKey.TREATMENT, treatments(true));

        add(GemstoneType.SAPPHIRE, GemstoneFacetKey.COLOR, o("BLUE", "Xanh lam", "Blue"), o("DEEP_BLUE", "Xanh lam đậm", "Deep blue"), o("LIGHT_BLUE", "Xanh lam nhạt", "Light blue"),
                o("PINK", "Hồng", "Pink"), o("YELLOW", "Vàng", "Yellow"), o("GREEN", "Xanh lá", "Green"), o("PURPLE", "Tím", "Purple"), o("WHITE", "Trắng", "White"), o("ORANGE", "Cam", "Orange"), o("COLOR_CHANGE", "Đổi màu", "Color change"));
        add(GemstoneType.SAPPHIRE, GemstoneFacetKey.ORIGIN, o("MYANMAR", "Myanmar", "Myanmar"), o("SRI_LANKA", "Sri Lanka", "Sri Lanka"), o("THAILAND", "Thái Lan", "Thailand"));
        add(GemstoneType.SAPPHIRE, GemstoneFacetKey.TREATMENT, o("UNTREATED", "Không xử lý nhiệt", "Untreated"), o("HEATED", "Gia nhiệt", "Heated"), o("DIFFUSION", "Khuếch tán / Diffusion", "Diffusion"), o("FILLED", "Đã lấp đầy", "Filled"), o("OTHER", "Xử lý khác", "Other"));

        add(GemstoneType.NEPHRITE, GemstoneFacetKey.COLOR, o("WHITE", "Trắng", "White"), o("CREAM", "Trắng kem", "Cream"), o("LIGHT_GREEN", "Xanh nhạt", "Light green"), o("GREEN", "Xanh lá", "Green"), o("DARK_GREEN", "Xanh đậm", "Dark green"), o("YELLOW", "Vàng", "Yellow"), o("BROWN", "Nâu", "Brown"), o("GRAY", "Xám", "Gray"), o("BLACK", "Đen", "Black"));
        add(GemstoneType.NEPHRITE, GemstoneFacetKey.ORIGIN, o("CHINA", "Trung Quốc", "China"), o("CANADA", "Canada", "Canada"), o("NEW_ZEALAND", "New Zealand", "New Zealand"));
        add(GemstoneType.NEPHRITE, GemstoneFacetKey.TREATMENT, treatments(false));

        add(GemstoneType.AGATE, GemstoneFacetKey.GRADE, o("BANDED_AGATE", "Mã não vân", "Banded agate"), o("MOSS_AGATE", "Mã não rêu", "Moss agate"), o("DENDRITIC_AGATE", "Mã não dendritic", "Dendritic agate"), o("EYE_AGATE", "Mã não mắt", "Eye agate"), o("FIRE_AGATE", "Mã não lửa", "Fire agate"), o("ONYX", "Onyx", "Onyx"), o("SARDONYX", "Sardonyx", "Sardonyx"));
        add(GemstoneType.AGATE, GemstoneFacetKey.COLOR, o("RED", "Đỏ", "Red"), o("BROWN", "Nâu", "Brown"), o("BLACK", "Đen", "Black"), o("WHITE", "Trắng", "White"));
        add(GemstoneType.AGATE, GemstoneFacetKey.ORIGIN, o("BRAZIL", "Brazil", "Brazil"), o("URUGUAY", "Uruguay", "Uruguay"));
        add(GemstoneType.AGATE, GemstoneFacetKey.TREATMENT, o("DYED", "Nhuộm màu", "Dyed"), o("HEATED", "Gia nhiệt", "Heated"), o("OTHER", "Xử lý khác", "Other"));
    }

    private GemstoneFacetRegistry() { }
    private static Option o(String code, String vi, String en) { return new Option(code, vi, en); }
    private static Option[] treatments(boolean ruby) { return ruby
            ? new Option[]{o("UNTREATED", "Không xử lý nhiệt", "Untreated"), o("HEATED", "Gia nhiệt", "Heated"), o("GLASS_FILLED", "Glass-filled", "Glass-filled"), o("FRACTURE_FILLED", "Fracture-filled", "Fracture-filled"), o("DIFFUSION", "Khuếch tán / Diffusion", "Diffusion"), o("OTHER", "Xử lý khác", "Other")}
            : new Option[]{o("UNTREATED", "Không xử lý nhiệt", "Untreated"), o("HEATED", "Gia nhiệt", "Heated"), o("OTHER", "Xử lý khác", "Other")}; }
    private static void add(GemstoneType type, GemstoneFacetKey key, Option... options) { VALUES.computeIfAbsent(type, ignored -> new EnumMap<>(GemstoneFacetKey.class)).put(key, List.of(options)); }
    public static List<Option> options(GemstoneType type, GemstoneFacetKey key) { return VALUES.getOrDefault(type, new EnumMap<>(GemstoneFacetKey.class)).getOrDefault(key, List.of()); }
    public static Set<String> codes(GemstoneFacetKey key) { return VALUES.values().stream().flatMap(map -> options(map, key).stream()).map(Option::code).collect(Collectors.toUnmodifiableSet()); }
    private static List<Option> options(Map<GemstoneFacetKey, List<Option>> values, GemstoneFacetKey key) { return values.getOrDefault(key, List.of()); }
    public static Option option(GemstoneFacetKey key, String code) { return VALUES.values().stream().flatMap(map -> options(map, key).stream()).filter(value -> value.code().equals(code)).findFirst().orElse(null); }
    public static void validate(Set<String> gemstoneTypes, Set<String> grades, Set<String> colors, Set<String> origins, Set<String> treatments) {
        EnumSet<GemstoneType> selected = gemstoneTypes.stream().map(GemstoneType::parse).collect(Collectors.toCollection(() -> EnumSet.noneOf(GemstoneType.class)));
        validateAttribute(selected, GemstoneFacetKey.GRADE, grades, "stoneGrade");
        validateAttribute(selected, GemstoneFacetKey.COLOR, colors, "stoneColor");
        validateAttribute(selected, GemstoneFacetKey.ORIGIN, origins, "stoneOrigin");
        validateAttribute(selected, GemstoneFacetKey.TREATMENT, treatments, "stoneTreatment");
    }
    private static void validateAttribute(Set<GemstoneType> selected, GemstoneFacetKey key, Set<String> values, String field) {
        Set<String> known = codes(key);
        for (String value : values) if (!known.contains(value) || (!selected.isEmpty() && selected.stream().noneMatch(type -> options(type, key).stream().anyMatch(option -> option.code().equals(value))))) throw CatalogFailure.validation(field);
    }
    public static String label(GemstoneFacetKey key, String code, String locale) { Option option = option(key, code); return option == null ? code : option.label(locale); }
    public static Map<GemstoneType, EnumMap<GemstoneFacetKey, List<Option>>> all() { return Map.copyOf(VALUES); }
}
