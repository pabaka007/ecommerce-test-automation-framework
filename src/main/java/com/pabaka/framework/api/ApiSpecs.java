package com.pabaka.framework.api;

import com.pabaka.framework.config.ConfigReader;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.parsing.Parser;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.hamcrest.Matcher;

import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;

/**
 * Shared REST Assured request and response specifications.
 * <p>
 * Every API test starts from {@link #request()} and validates with {@link #ok()},
 * {@link #respondedWith(int, String)} or {@link #rejectedWith(int, String)}, so base URI, headers, logging and the generic checks
 * (status, response time) are defined once instead of being repeated in each test.
 * <p>
 * Two quirks of the automationexercise.com API are handled here, not in the tests:
 * <ul>
 *   <li>The HTTP status is always {@code 200}; the real outcome is the {@code responseCode}
 *       field in the body. Both are checked, so a genuine HTTP error still fails loudly.</li>
 *   <li>JSON is served as {@code text/html}, so that content type is registered with the
 *       JSON parser, otherwise body matchers would try to parse the payload as HTML.</li>
 * </ul>
 * Every request and response is also attached to the Allure report of the test that sent it
 * ({@link AllureRestAssured} filter), so an API failure can be diagnosed from the report alone.
 * Only throwaway test data travels in these calls (random emails and passwords of accounts that are deleted
 * after the test), so nothing sensitive ends up in the report.
 * <p>
 * Specs are built once and only read afterwards, so they are safe to share across parallel tests.
 */
public final class ApiSpecs {

    private static final RequestSpecification REQUEST = new RequestSpecBuilder()
            .setBaseUri(ConfigReader.get("api.base.url"))
            .setAccept(ContentType.JSON)
            .addFilter(new AllureRestAssured())
            // Full request + response in the log only when an assertion fails: quiet green runs,
            // complete evidence for red ones.
            .setConfig(RestAssuredConfig.config()
                    .logConfig(LogConfig.logConfig().enableLoggingOfRequestAndResponseIfValidationFails()))
            .build();

    private static final long MAX_RESPONSE_MS = ConfigReader.getInt("api.max.response.ms");

    private ApiSpecs() {
    }

    /**
     * Base request: API base URI, JSON accept header, log-on-failure.
     */
    public static RequestSpecification request() {
        return REQUEST;
    }

    /**
     * A successful call: HTTP 200, {@code responseCode} 200, within the configured response time.
     */
    public static ResponseSpecification ok() {
        return baseResponse()
                .expectBody("responseCode", equalTo(200))
                .build();
    }

    /**
     * A call the API refuses: HTTP 200 transport, but the body carries the error code and message,
     * e.g. {@code rejectedWith(405, "This request method is not supported.")}.
     */
    public static ResponseSpecification rejectedWith(int responseCode, String message) {
        return respondedWith(responseCode, message);
    }

    /**
     * Any outcome reported as a code plus message, e.g. {@code respondedWith(201, "User created!")}.
     * Account endpoints answer this way on success too, so this is the general form and
     * {@link #rejectedWith(int, String)} is the same check named for negative tests.
     */
    public static ResponseSpecification respondedWith(int responseCode, String message) {
        return respondedWith(responseCode, equalTo(message));
    }

    /**
     * Same as {@link #respondedWith(int, String)}, but the message is checked with a matcher, e.g.
     * {@code containsStringIgnoringCase("not found")}, for messages whose exact wording is not part
     * of the contract under test.
     */
    public static ResponseSpecification respondedWith(int responseCode, Matcher<? super String> message) {
        return baseResponse()
                .expectBody("responseCode", equalTo(responseCode))
                .expectBody("message", message)
                .build();
    }

    /**
     * Negative-test name for {@link #respondedWith(int, Matcher)}.
     */
    public static ResponseSpecification rejectedWith(int responseCode, Matcher<? super String> message) {
        return respondedWith(responseCode, message);
    }

    private static ResponseSpecBuilder baseResponse() {
        return new ResponseSpecBuilder()
                .registerParser("text/html", Parser.JSON)
                .expectStatusCode(200)
                .expectResponseTime(lessThan(MAX_RESPONSE_MS), TimeUnit.MILLISECONDS);
    }
}
