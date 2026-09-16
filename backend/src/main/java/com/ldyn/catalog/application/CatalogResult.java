package com.ldyn.catalog.application;

import com.ldyn.catalog.domain.CatalogPage;
import java.util.List;

public record CatalogResult<T>(List<T> items, long totalElements, CatalogPage page) {
    public CatalogResult { items = List.copyOf(items); }
}
