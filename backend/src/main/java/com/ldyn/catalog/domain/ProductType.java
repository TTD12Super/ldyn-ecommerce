package com.ldyn.catalog.domain;

public enum ProductType {
    BANGLE("Vòng kiềng", "Bangle"), BRACELET("Vòng tay", "Bracelet"), BEAD_BRACELET("Vòng hạt", "Bead bracelet"),
    CUFF("Vòng cuff / Vòng bản hở", "Cuff"), RING("Nhẫn", "Ring"), HOLOLYTH_RING("Nhẫn nguyên khối", "Hololith ring"),
    NECKLACE("Dây chuyền", "Necklace"), BEAD_NECKLACE("Chuỗi hạt", "Bead necklace"), PENDANT("Mặt dây / Mặt ngọc", "Pendant"),
    JADE_PLAQUE("Ngọc bội / Mặt bài", "Jade plaque"), EARRINGS("Bông tai", "Earrings"), STUD_EARRINGS("Bông tai đinh", "Stud earrings"),
    DROP_EARRINGS("Bông tai thả", "Drop earrings"), BROOCH("Trâm cài", "Brooch"), ANKLET("Lắc chân", "Anklet"),
    CHARM("Charm", "Charm"), JEWELRY_SET("Bộ trang sức", "Jewelry set"), LOOSE_STONE("Đá rời", "Loose stone"),
    CABOCHON("Cabochon", "Cabochon"), CARVING("Vật phẩm chạm khắc", "Carving"), ORNAMENT("Vật phẩm trang trí", "Ornament"), OTHER("Khác", "Other");

    private final String vi;
    private final String en;
    ProductType(String vi, String en) { this.vi = vi; this.en = en; }
    public String label(String locale) { return "en".equals(locale) ? en : vi; }
    public static ProductType parse(String code) {
        try { return valueOf(code); } catch (RuntimeException exception) { throw CatalogFailure.validation("productType"); }
    }
}
