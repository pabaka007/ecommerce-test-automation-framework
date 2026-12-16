package com.pabaka.framework.api;

import com.pabaka.framework.api.models.ApiUser;
import com.pabaka.framework.api.models.UserDetailResponse;
import com.pabaka.framework.models.UserAccount;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static io.restassured.RestAssured.given;

/**
 * Service object for the account endpoints ({@code /createAccount}, {@code /verifyLogin},
 * {@code /updateAccount}, {@code /getUserDetailByEmail}, {@code /deleteAccount}).
 * <p>
 * Unlike {@link CatalogApiClient}, most methods here return the raw {@link Response}: for account
 * calls the {@code responseCode} and {@code message} <i>are</i> the behaviour under test (201 vs 400
 * for a duplicate email, 200 vs 404 for a login), so the test applies the expected spec itself.
 * {@link #registerUser(UserAccount)} is the exception: it is a setup step, so it validates the
 * 201 contract immediately and a broken precondition fails with a clear message, not as a
 * confusing assertion later in the test. {@link #getUserDetails(String)} is typed for the same
 * reason: it is how tests <i>read</i> server state, not the behaviour being checked.
 * <p>
 * Accounts are described by the same {@link UserAccount} record the UI signup tests use, so a
 * user created through the API is the same user the UI would create.
 */
public final class AccountApiClient {

    /** Message the API returns with {@code responseCode} 201 for a new account. */
    public static final String USER_CREATED = "User created!";

    /** Message {@code /verifyLogin} returns with {@code responseCode} 200 for valid credentials. */
    public static final String USER_EXISTS = "User exists!";

    /** Message {@code /verifyLogin} returns with {@code responseCode} 404 for unknown credentials. */
    public static final String USER_NOT_FOUND = "User not found!";

    /** Message the API returns with {@code responseCode} 200 after {@code /updateAccount}. */
    public static final String USER_UPDATED = "User updated!";

    /** Message the API returns with {@code responseCode} 200 after {@code /deleteAccount}. */
    public static final String ACCOUNT_DELETED = "Account deleted!";

    private AccountApiClient() {
    }

    /**
     * {@code POST /createAccount} with every field of {@code user} as form parameters.
     */
    public static Response createAccount(UserAccount user) {
        return given()
                .spec(ApiSpecs.request())
                .formParams(toFormParams(user))
                .when()
                .post(ApiEndpoints.CREATE_ACCOUNT);
    }

    /**
     * Creates {@code user} and fails fast unless the API confirms it with {@code responseCode} 201.
     * Use it for test setup; use {@link #createAccount(UserAccount)} when creation itself is tested.
     */
    public static void registerUser(UserAccount user) {
        createAccount(user)
                .then()
                .spec(ApiSpecs.respondedWith(201, USER_CREATED));
    }

    /**
     * {@code POST /verifyLogin} with the given credentials.
     */
    public static Response verifyLogin(String email, String password) {
        return given()
                .spec(ApiSpecs.request())
                .formParam("email", email)
                .formParam("password", password)
                .when()
                .post(ApiEndpoints.VERIFY_LOGIN);
    }

    /**
     * {@code PUT /updateAccount} with every field of {@code user} as form parameters. The server
     * finds the account by {@code email} + {@code password} and overwrites the other fields, so
     * pass a copy of the registered user with only the profile fields changed.
     */
    public static Response updateAccount(UserAccount user) {
        return given()
                .spec(ApiSpecs.request())
                .formParams(toFormParams(user))
                .when()
                .put(ApiEndpoints.UPDATE_ACCOUNT);
    }

    /**
     * {@code GET /getUserDetailByEmail?email=...} without validating the result, for tests that
     * check the error responses.
     */
    public static Response getUserDetailByEmail(String email) {
        return given()
                .spec(ApiSpecs.request())
                .queryParam("email", email)
                .when()
                .get(ApiEndpoints.GET_USER_DETAIL_BY_EMAIL);
    }

    /**
     * The profile the server stores for {@code email}. Validates the {@link ApiSpecs#ok()} contract
     * first, so an unknown email fails here with the API's own message instead of a null user.
     */
    public static ApiUser getUserDetails(String email) {
        return getUserDetailByEmail(email)
                .then()
                .spec(ApiSpecs.ok())
                .extract()
                // Explicit mapper for the same reason as in CatalogApiClient: JSON served as text/html.
                .as(UserDetailResponse.class, ObjectMapperType.JACKSON_2)
                .user();
    }

    /**
     * {@code DELETE /deleteAccount}; the endpoint reads the credentials from a form-encoded body.
     */
    public static Response deleteAccount(String email, String password) {
        return given()
                .spec(ApiSpecs.request())
                .formParam("email", email)
                .formParam("password", password)
                .when()
                .delete(ApiEndpoints.DELETE_ACCOUNT);
    }

    /**
     * Maps a {@link UserAccount} to the parameter names {@code /createAccount} expects.
     * Insertion order is kept so logged requests read in the same order as the signup form.
     * Optional values the record allows to be {@code null} are sent as empty strings, the same
     * as leaving the field blank on the form.
     */
    static Map<String, String> toFormParams(UserAccount user) {
        UserAccount.Address address = user.address();
        Map<String, String> params = new LinkedHashMap<>();
        params.put("name", user.name());
        params.put("email", user.email());
        params.put("password", user.password());
        params.put("title", user.title().label());
        params.put("birth_date", String.valueOf(user.dateOfBirth().getDayOfMonth()));
        params.put("birth_month", String.valueOf(user.dateOfBirth().getMonthValue()));
        params.put("birth_year", String.valueOf(user.dateOfBirth().getYear()));
        params.put("firstname", orEmpty(user.firstName()));
        params.put("lastname", orEmpty(user.lastName()));
        params.put("company", orEmpty(address.company()));
        params.put("address1", orEmpty(address.address1()));
        params.put("address2", orEmpty(address.address2()));
        params.put("country", orEmpty(address.country()));
        params.put("state", orEmpty(address.state()));
        params.put("city", orEmpty(address.city()));
        params.put("zipcode", orEmpty(address.zipcode()));
        params.put("mobile_number", orEmpty(user.mobileNumber()));
        return params;
    }

    private static String orEmpty(String value) {
        return Objects.toString(value, "");
    }
}
