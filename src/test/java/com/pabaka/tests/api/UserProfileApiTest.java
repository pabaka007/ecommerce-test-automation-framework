package com.pabaka.tests.api;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiEndpoints;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.api.models.ApiUser;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseAccountApiTest;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.testng.Assert.assertEquals;

/**
 * API tests for reading and changing a stored profile: {@code GET /getUserDetailByEmail} and
 * {@code PUT /updateAccount}.
 * <p>
 * The tests verify state, not just status codes: an update is only "passed" when a fresh read of
 * the profile shows every changed field, and a rejected update when the profile is unchanged.
 * Profiles are compared as whole {@link ApiUser} records built with
 * {@link ApiUser#expectedFor(long, UserAccount)}, so a failure lists every wrong field at once.
 */
public class UserProfileApiTest extends BaseAccountApiTest {

    @Test(groups = {"api", "smoke"},
            description = "GET /getUserDetailByEmail returns exactly the profile sent to POST /createAccount")
    public void userDetailsShouldMatchRegisteredProfile() {
        UserAccount user = givenRegisteredUser();

        ApiUser stored = AccountApiClient.getUserDetails(user.email());

        assertEquals(stored, ApiUser.expectedFor(stored.id(), user),
                "Stored profile should match the data the account was created with");
    }

    @Test(groups = {"api", "regression"},
            description = "PUT /updateAccount changes every profile field; the account keeps its id and credentials")
    public void updateAccountShouldPersistEveryChangedField() {
        UserAccount original = givenRegisteredUser();
        long id = AccountApiClient.getUserDetails(original.email()).id();
        UserAccount updated = TestDataUtils.updatedProfileOf(original);

        AccountApiClient.updateAccount(updated)
                .then()
                .spec(ApiSpecs.respondedWith(200, AccountApiClient.USER_UPDATED));
        trackForCleanup(updated);

        // Re-read instead of trusting the 200: the update has to be visible to the next caller.
        // Same id proves the account was updated in place, not deleted and re-created.
        assertEquals(AccountApiClient.getUserDetails(original.email()), ApiUser.expectedFor(id, updated),
                "Profile after update should contain every changed field");
        AccountApiClient.verifyLogin(updated.email(), updated.password())
                .then()
                .spec(ApiSpecs.respondedWith(200, AccountApiClient.USER_EXISTS));
    }

    @Test(groups = {"api", "regression"},
            description = "PUT /updateAccount with a wrong password is rejected and leaves the profile unchanged")
    public void updateAccountWithWrongPasswordShouldNotChangeProfile() {
        UserAccount original = givenRegisteredUser();
        UserAccount wrongPassword = TestDataUtils.updatedProfileOf(original)
                .withPassword(original.password() + "-wrong");

        AccountApiClient.updateAccount(wrongPassword)
                .then()
                .spec(ApiSpecs.rejectedWith(404, containsStringIgnoringCase("not found")));

        ApiUser stored = AccountApiClient.getUserDetails(original.email());
        assertEquals(stored, ApiUser.expectedFor(stored.id(), original),
                "A rejected update must not change any stored field");
    }

    @Test(groups = {"api", "regression"},
            description = "GET /getUserDetailByEmail for an email that was never registered returns responseCode 404")
    public void userDetailsForUnknownEmailShouldReturnNotFound() {
        AccountApiClient.getUserDetailByEmail(TestDataUtils.uniqueEmail("qa.unknown"))
                .then()
                .spec(ApiSpecs.rejectedWith(404, containsStringIgnoringCase("not found")));
    }

    @Test(groups = {"api", "regression"},
            description = "GET /getUserDetailByEmail without the email parameter is rejected with responseCode 400")
    public void userDetailsWithoutEmailShouldBeRejected() {
        given()
                .spec(ApiSpecs.request())
                .when()
                .get(ApiEndpoints.GET_USER_DETAIL_BY_EMAIL)
                .then()
                .spec(ApiSpecs.rejectedWith(400, containsString("email parameter is missing")));
    }
}
