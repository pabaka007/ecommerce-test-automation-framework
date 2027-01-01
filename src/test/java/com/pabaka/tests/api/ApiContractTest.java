package com.pabaka.tests.api;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiEndpoints;
import com.pabaka.framework.api.ApiSchemas;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.tests.base.BaseAccountApiTest;
import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.UUID;
import java.util.function.Supplier;

import static io.restassured.RestAssured.given;

/**
 * Contract tests: every endpoint's raw response body is validated against its JSON Schema
 * ({@link ApiSchemas}), for success and error responses alike.
 * <p>
 * The functional API tests check <i>values</i> through typed records; these check the <i>shape</i> those
 * records rely on, before Jackson gets a chance to hide a missing field behind a {@code null}. When an
 * endpoint changes a field's type or drops one, this class fails with the exact JSON pointer, and the
 * functional tests' failures (if any) can be read in that light.
 * <p>
 * Extends {@link BaseAccountApiTest} only for the user-detail contract, which needs a real account
 * (created and always deleted by the fixture). The other tests create nothing, so clean-up is a no-op.
 */
public class ApiContractTest extends BaseAccountApiTest {

    @Test(groups = {"api", "smoke"},
            description = "GET /productsList conforms to the product list schema")
    public void productsListShouldMatchSchema() {
        given()
                .spec(ApiSpecs.request())
                .when()
                .get(ApiEndpoints.PRODUCTS_LIST)
                .then()
                .spec(ApiSpecs.ok())
                .body(ApiSchemas.matches(ApiSchemas.PRODUCTS_LIST));
    }

    @Test(groups = {"api", "smoke"},
            description = "GET /brandsList conforms to the brand list schema")
    public void brandsListShouldMatchSchema() {
        given()
                .spec(ApiSpecs.request())
                .when()
                .get(ApiEndpoints.BRANDS_LIST)
                .then()
                .spec(ApiSpecs.ok())
                .body(ApiSchemas.matches(ApiSchemas.BRANDS_LIST));
    }

    @DataProvider(name = "searchTerms")
    public Object[][] searchTerms() {
        return new Object[][]{
                {"top"},
                {"jeans"},
                // no matches: the contract still holds, with an empty products array
                {"no-such-product-" + UUID.randomUUID()},
        };
    }

    @Test(groups = {"api", "regression"}, dataProvider = "searchTerms",
            description = "POST /searchProduct conforms to the product list schema, with and without matches")
    public void searchProductShouldMatchProductListSchema(String term) {
        given()
                .spec(ApiSpecs.request())
                .formParam(ApiEndpoints.SEARCH_PRODUCT_PARAM, term)
                .when()
                .post(ApiEndpoints.SEARCH_PRODUCT)
                .then()
                .spec(ApiSpecs.ok())
                .body(ApiSchemas.matches(ApiSchemas.PRODUCTS_LIST));
    }

    @Test(groups = {"api", "regression"},
            description = "GET /getUserDetailByEmail for a registered user conforms to the user detail schema")
    public void userDetailShouldMatchSchema() {
        UserAccount user = givenRegisteredUser();

        AccountApiClient.getUserDetailByEmail(user.email())
                .then()
                .spec(ApiSpecs.ok())
                .body(ApiSchemas.matches(ApiSchemas.USER_DETAIL));
    }

    @DataProvider(name = "errorCalls")
    public Object[][] errorCalls() {
        return new Object[][]{
                {"POST /productsList (405)",
                        (Supplier<Response>) () -> CatalogApiClient.send("POST", ApiEndpoints.PRODUCTS_LIST)},
                {"POST /searchProduct without term (400)",
                        (Supplier<Response>) () -> CatalogApiClient.send("POST", ApiEndpoints.SEARCH_PRODUCT)},
                {"POST /verifyLogin unknown user (404)",
                        (Supplier<Response>) () -> AccountApiClient.verifyLogin(
                                "nobody-" + UUID.randomUUID() + "@example.com", "wrong-password")},
                {"DELETE /verifyLogin (405)",
                        (Supplier<Response>) () -> CatalogApiClient.send("DELETE", ApiEndpoints.VERIFY_LOGIN)},
        };
    }

    /**
     * The exact codes and messages are asserted by the functional tests; here the point is that every
     * error has the same machine-readable shape a client can rely on.
     */
    @Test(groups = {"api", "regression"}, dataProvider = "errorCalls",
            description = "Error responses (400, 404, 405) share the code + message schema")
    public void errorResponseShouldMatchMessageSchema(String call, Supplier<Response> request) {
        log.info("Checking message contract of {}", call);
        request.get()
                .then()
                .statusCode(200)
                .body(ApiSchemas.matches(ApiSchemas.API_MESSAGE));
    }
}
