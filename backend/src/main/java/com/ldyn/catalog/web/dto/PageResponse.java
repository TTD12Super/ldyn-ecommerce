package com.ldyn.catalog.web.dto;

import com.ldyn.catalog.application.CatalogResult;
import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> items, int page, int size, long totalElements, long totalPages) {
    public static <S,T> PageResponse<T> from(CatalogResult<S> result, Function<S,T> mapper) {
        int size = result.page().size();
        return new PageResponse<>(result.items().stream().map(mapper).toList(), result.page().page(), size,
                result.totalElements(), (result.totalElements() + size - 1) / size);
    }
}
