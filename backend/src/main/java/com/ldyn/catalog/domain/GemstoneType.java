package com.ldyn.catalog.domain;

import java.util.Arrays;

public enum GemstoneType {
    JADEITE("Phỉ thúy", "Jadeite"), NEPHRITE("Ngọc bích", "Nephrite"), RUBY("Ruby", "Ruby"),
    SAPPHIRE("Sapphire", "Sapphire"), AGATE("Mã não", "Agate"), CHALCEDONY("Canxedon", "Chalcedony"),
    EMERALD("Emerald", "Emerald"), AQUAMARINE("Aquamarine", "Aquamarine"), QUARTZ("Thạch anh", "Quartz"),
    AMETHYST("Thạch anh tím", "Amethyst"), CITRINE("Thạch anh vàng", "Citrine"), TOURMALINE("Tourmaline", "Tourmaline"),
    SPINEL("Spinel", "Spinel"), TOPAZ("Topaz", "Topaz"), PERIDOT("Peridot", "Peridot"),
    GARNET("Garnet", "Garnet"), OPAL("Opal", "Opal"), ZIRCON("Zircon", "Zircon");

    private final String vi;
    private final String en;
    GemstoneType(String vi, String en) { this.vi = vi; this.en = en; }
    public String label(String locale) { return "en".equals(locale) ? en : vi; }
    public static GemstoneType parse(String code) {
        try { return valueOf(code); } catch (RuntimeException exception) { throw CatalogFailure.validation("gemstoneType"); }
    }
    public static boolean contains(String code) { return Arrays.stream(values()).anyMatch(value -> value.name().equals(code)); }
}
