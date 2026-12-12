package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One brand from {@code GET /brandsList}, e.g. {@code {"id": 1, "brand": "Polo"}}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApiBrand(int id, String brand) {
}
