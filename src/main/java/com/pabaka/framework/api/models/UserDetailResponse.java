package com.pabaka.framework.api.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Body of {@code GET /getUserDetailByEmail}: {@code {"responseCode": 200, "user": {...}}}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserDetailResponse(int responseCode, ApiUser user) {
}
