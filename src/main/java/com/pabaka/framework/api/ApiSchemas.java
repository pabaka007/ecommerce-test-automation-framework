package com.pabaka.framework.api;

import io.restassured.module.jsv.JsonSchemaValidator;
import org.hamcrest.Matcher;

import java.net.URL;

/**
 * JSON Schema contracts for the API responses, kept as files under {@code src/main/resources/schemas}.
 * <p>
 * The typed clients map responses to records that ignore unknown fields, and Jackson quietly turns a
 * missing field into {@code null} or {@code 0}. That keeps functional tests readable, but it means they can
 * pass on a response whose <i>shape</i> changed: an {@code id} sent as {@code "1"}, a dropped {@code category}.
 * A schema pins the shape down in one declarative file that developers can read too:
 * required fields, their types and formats, checked on the raw body before any mapping.
 * <p>
 * The schemas are deliberately tolerant readers: they require what consumers rely on and allow extra
 * fields, so an additive API change is not reported as a regression.
 * <p>
 * Usage, after the usual status checks:
 * <pre>{@code
 * given().spec(ApiSpecs.request())
 *         .get(ApiEndpoints.PRODUCTS_LIST)
 *         .then()
 *         .spec(ApiSpecs.ok())
 *         .body(ApiSchemas.matches(ApiSchemas.PRODUCTS_LIST));
 * }</pre>
 * The matcher checks the body as text, so it works even though this API labels its JSON as
 * {@code text/html}.
 */
public final class ApiSchemas {

    /** {@code GET /productsList} and {@code POST /searchProduct} (same body shape). */
    public static final String PRODUCTS_LIST = "schemas/products-list.schema.json";

    /** {@code GET /brandsList}. */
    public static final String BRANDS_LIST = "schemas/brands-list.schema.json";

    /** {@code GET /getUserDetailByEmail} for a known email. */
    public static final String USER_DETAIL = "schemas/user-detail.schema.json";

    /** Any {@code {"responseCode": ..., "message": ...}} body: errors and account results. */
    public static final String API_MESSAGE = "schemas/api-message.schema.json";

    private ApiSchemas() {
    }

    /**
     * A Hamcrest matcher that passes when a JSON string conforms to the schema at {@code schemaPath}
     * (a classpath resource, one of the constants above). On failure the report lists every violation
     * with its JSON pointer, e.g. {@code /products/3/id: instance type (string) does not match ... (integer)}.
     *
     * @throws IllegalArgumentException if the schema file is not on the classpath, so a typo in a path fails
     *                                  as a framework error instead of a confusing assertion
     */
    public static Matcher<?> matches(String schemaPath) {
        URL schema = Thread.currentThread().getContextClassLoader().getResource(schemaPath);
        if (schema == null) {
            throw new IllegalArgumentException("JSON schema not found on the classpath: " + schemaPath);
        }
        return JsonSchemaValidator.matchesJsonSchemaInClasspath(schemaPath);
    }
}
