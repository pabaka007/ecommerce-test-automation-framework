package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Body of {@code GET /brandsList}: {@code {"responseCode": 200, "brands": [...]}}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BrandsListResponse(int responseCode, List<ApiBrand> brands) {

    public BrandsListResponse {
        brands = brands == null ? List.of() : List.copyOf(brands);
    }
}
