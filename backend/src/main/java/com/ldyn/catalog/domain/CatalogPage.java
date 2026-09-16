package com.ldyn.catalog.domain;

import java.util.Set;

public record CatalogPage(int page, int size, String sortField, boolean descending) {
    public static CatalogPage parse(String page, String size, String sort, boolean products) {
        try {
            int pageNumber = Integer.parseInt(page), pageSize = Integer.parseInt(size);
            if (pageNumber < 0 || pageNumber > 1_000_000 || pageSize < 1 || pageSize > 100) {
                throw CatalogFailure.validation("pagination");
            }
            String[] pieces = sort.split(",", -1);
            Set<String> fields = products ? Set.of("createdAt", "slug", "sellingPriceVnd") : Set.of("createdAt", "slug");
            if (pieces.length != 2 || !fields.contains(pieces[0]) || !Set.of("asc", "desc").contains(pieces[1])) {
                throw CatalogFailure.validation("sort");
            }
            return new CatalogPage(pageNumber, pageSize, pieces[0], pieces[1].equals("desc"));
        } catch (NumberFormatException exception) {
            throw CatalogFailure.validation("pagination");
        }
    }
    public long offset() { return (long) page * size; }
    /** SQL fragments only come from this allowlist; submitted sort text is never interpolated. */
    public String orderBy() {
        String column = switch (sortField) {
            case "createdAt" -> "created_at";
            case "slug" -> "slug";
            case "sellingPriceVnd" -> "selling_price_vnd";
            default -> throw CatalogFailure.validation("sort");
        };
        return "p." + column + (descending ? " DESC" : " ASC") + ", p.id ASC";
    }
}
