package com.pabaka.tests.unit;

import com.pabaka.framework.api.ApiSchemas;
import com.pabaka.framework.retry.NoRetry;
import org.hamcrest.Matcher;
import org.hamcrest.StringDescription;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Offline checks for the JSON schemas themselves: each one accepts a realistic response and rejects the
 * breaking changes it exists to catch.
 * <p>
 * A schema is a test oracle, and an oracle that accepts everything (a typo in {@code required}, a
 * wrong {@code $ref}) makes every contract test green for the wrong reason. These tests prove each schema
 * can fail, without a network, so a live contract failure always points at the API, not the schema.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class ApiSchemasTest {

    private static final String PRODUCT = """
            {"id": 1, "name": "Blue Top", "price": "Rs. 500", "brand": "Polo",
             "category": {"usertype": {"usertype": "Women"}, "category": "Tops"}}""";

    private static final String USER = """
            {"id": 12345, "name": "Pabaka QA", "email": "qa.signup.3f2a9c1b7d@example.com", "title": "Mr",
             "birth_day": "21", "birth_month": "8", "birth_year": "1999",
             "first_name": "Pabaka", "last_name": "Tester", "company": "",
             "address1": "221B Test Street", "address2": "", "country": "India",
             "state": "Odisha", "city": "Bhubaneswar", "zipcode": "751001"}""";

    @DataProvider(name = "validBodies")
    public Object[][] validBodies() {
        return new Object[][]{
                {ApiSchemas.PRODUCTS_LIST, "{\"responseCode\": 200, \"products\": [" + PRODUCT + "]}"},
                {ApiSchemas.PRODUCTS_LIST, "{\"responseCode\": 200, \"products\": []}"},
                {ApiSchemas.PRODUCTS_LIST, "{\"responseCode\": 200, \"products\": ["
                        + PRODUCT.replace("\"Rs. 500\"", "\"Rs. 1,200\"") + "]}"},
                // tolerant reader: a field added by the API is not a breaking change
                {ApiSchemas.PRODUCTS_LIST, "{\"responseCode\": 200, \"products\": ["
                        + PRODUCT.replace("\"id\": 1,", "\"id\": 1, \"rating\": 4.5,") + "]}"},
                {ApiSchemas.BRANDS_LIST, "{\"responseCode\": 200, \"brands\": [{\"id\": 1, \"brand\": \"Polo\"}]}"},
                {ApiSchemas.USER_DETAIL, "{\"responseCode\": 200, \"user\": " + USER + "}"},
                {ApiSchemas.API_MESSAGE, "{\"responseCode\": 405, \"message\": \"This request method is not supported.\"}"},
                {ApiSchemas.API_MESSAGE, "{\"responseCode\": 201, \"message\": \"User created!\"}"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "validBodies",
            description = "Each schema accepts a realistic response body")
    public void schemaShouldAcceptValidBody(String schema, String body) {
        Matcher<?> matcher = ApiSchemas.matches(schema);
        if (!matcher.matches(body)) {
            StringDescription mismatch = new StringDescription();
            matcher.describeMismatch(body, mismatch);
            Assert.fail(schema + " should accept the body, but: " + mismatch);
        }
    }

    @DataProvider(name = "breakingChanges")
    public Object[][] breakingChanges() {
        return new Object[][]{
                {ApiSchemas.PRODUCTS_LIST, "missing responseCode", "{\"products\": []}"},
                {ApiSchemas.PRODUCTS_LIST, "error code in a data response", "{\"responseCode\": 400, \"products\": []}"},
                {ApiSchemas.PRODUCTS_LIST, "products is not an array", "{\"responseCode\": 200, \"products\": {}}"},
                {ApiSchemas.PRODUCTS_LIST, "id sent as a string",
                        products(PRODUCT.replace("\"id\": 1", "\"id\": \"1\""))},
                {ApiSchemas.PRODUCTS_LIST, "price without currency",
                        products(PRODUCT.replace("\"Rs. 500\"", "\"500\""))},
                {ApiSchemas.PRODUCTS_LIST, "blank name",
                        products(PRODUCT.replace("\"Blue Top\"", "\"  \""))},
                {ApiSchemas.PRODUCTS_LIST, "brand dropped",
                        products(PRODUCT.replace("\"brand\": \"Polo\",", ""))},
                {ApiSchemas.PRODUCTS_LIST, "category flattened to a string",
                        products(PRODUCT.replace(
                                "{\"usertype\": {\"usertype\": \"Women\"}, \"category\": \"Tops\"}", "\"Women > Tops\""))},
                {ApiSchemas.PRODUCTS_LIST, "usertype missing in category",
                        products(PRODUCT.replace("\"usertype\": {\"usertype\": \"Women\"}, ", ""))},
                {ApiSchemas.BRANDS_LIST, "empty brand list", "{\"responseCode\": 200, \"brands\": []}"},
                {ApiSchemas.BRANDS_LIST, "brand name is null",
                        "{\"responseCode\": 200, \"brands\": [{\"id\": 1, \"brand\": null}]}"},
                {ApiSchemas.USER_DETAIL, "zipcode dropped",
                        user(USER.replace(", \"zipcode\": \"751001\"", ""))},
                {ApiSchemas.USER_DETAIL, "id sent as a string",
                        user(USER.replace("\"id\": 12345", "\"id\": \"12345\""))},
                {ApiSchemas.USER_DETAIL, "malformed email",
                        user(USER.replace("qa.signup.3f2a9c1b7d@example.com", "not-an-email"))},
                {ApiSchemas.USER_DETAIL, "user missing (unknown email shape)",
                        "{\"responseCode\": 404, \"message\": \"Account not found with this email, try another email!\"}"},
                {ApiSchemas.API_MESSAGE, "message missing", "{\"responseCode\": 405}"},
                {ApiSchemas.API_MESSAGE, "responseCode as a string",
                        "{\"responseCode\": \"405\", \"message\": \"This request method is not supported.\"}"},
                {ApiSchemas.API_MESSAGE, "responseCode outside the HTTP range",
                        "{\"responseCode\": 42, \"message\": \"?\"}"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "breakingChanges",
            description = "Each schema rejects the breaking changes it is meant to catch")
    public void schemaShouldRejectBreakingChange(String schema, String change, String body) {
        Assert.assertFalse(ApiSchemas.matches(schema).matches(body),
                schema + " should reject a body with: " + change);
    }

    @Test(groups = {"unit"}, expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = ".*schemas/no-such\\.schema\\.json.*",
            description = "A schema path that is not on the classpath fails fast with the path in the message")
    public void unknownSchemaShouldFailFast() {
        ApiSchemas.matches("schemas/no-such.schema.json");
    }

    private static String products(String product) {
        return "{\"responseCode\": 200, \"products\": [" + product + "]}";
    }

    private static String user(String user) {
        return "{\"responseCode\": 200, \"user\": " + user + "}";
    }
}
