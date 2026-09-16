package com.ldyn.gemology.web.dto;

import com.ldyn.gemology.domain.ProductGemology;

public record GemologyResponse(AdminProfileResponse gemology, AdminJewelryResponse jewelry) {
    public static GemologyResponse from(ProductGemology value) {
        return new GemologyResponse(AdminProfileResponse.from(value.gemology()), AdminJewelryResponse.from(value.jewelry()));
    }
}
