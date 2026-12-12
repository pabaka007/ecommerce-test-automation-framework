package com.pabaka.framework.api;

import com.pabaka.framework.api.models.BrandsListResponse;
import com.pabaka.framework.api.models.ProductsListResponse;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

/**
 * Service object for the catalogue endpoints, the API-side counterpart of a page object:
 * tests say <i>what</i> they want ({@code getAllProducts()}) and this class knows <i>how</i>
 * (path, method, spec, deserialisation).
 * <p>
 * Typed methods validate the shared {@link ApiSpecs#ok()} contract before mapping, so a test
 * never asserts on a body that came back with an error code. {@link #send(String, String)}
 * returns the raw response for negative tests that need to check errors themselves.
 */
public final class CatalogApiClient {

    private CatalogApiClient() {
    }

    public static ProductsListResponse getAllProducts() {
        return given()
                .spec(ApiSpecs.request())
                .when()
                .get(ApiEndpoints.PRODUCTS_LIST)
                .then()
                .spec(ApiSpecs.ok())
                .extract()
                // Explicit mapper: the API labels its JSON as text/html, so content-type
                // based mapper detection would refuse it.
                .as(ProductsListResponse.class, ObjectMapperType.JACKSON_2);
    }

    public static BrandsListResponse getAllBrands() {
        return given()
                .spec(ApiSpecs.request())
                .when()
                .get(ApiEndpoints.BRANDS_LIST)
                .then()
                .spec(ApiSpecs.ok())
                .extract()
                .as(BrandsListResponse.class, ObjectMapperType.JACKSON_2);
    }

    /**
     * Sends any HTTP method to an endpoint without validating the result, e.g.
     * {@code send("POST", ApiEndpoints.PRODUCTS_LIST)} for unsupported-method checks.
     */
    public static Response send(String method, String path) {
        return given()
                .spec(ApiSpecs.request())
                .when()
                .request(method, path);
    }
}
