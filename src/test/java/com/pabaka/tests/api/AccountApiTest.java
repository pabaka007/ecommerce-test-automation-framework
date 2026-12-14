package com.pabaka.tests.api;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiEndpoints;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.api.CatalogApiClient;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.utils.TestDataUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;

/**
 * API tests for the account lifecycle: {@code /createAccount}, {@code /verifyLogin} and
 * {@code /deleteAccount}.
 * <p>
 * Every test that needs a user creates a brand-new one ({@link TestDataUtils#newUser()}, unique
 * email) and {@link #deleteCreatedUser()} removes it afterwards, pass or fail, so the tests are
 * independent and leave nothing behind. The user is held in a {@link ThreadLocal} for the same
 * reason as in {@code CheckoutTest}: one class instance is shared by all test methods, and with
 * {@code parallel="methods"} a plain field would be overwritten by another thread.
 * <p>
 * Doing this through the API takes well under a second per user, against several seconds of
 * form filling in the UI, which is why later hybrid tests will create their users here.
 */
public class AccountApiTest {

    private static final Logger log = LogManager.getLogger(AccountApiTest.class);

    private static final String USER_EXISTS = "User exists!";
    private static final String USER_NOT_FOUND = "User not found!";
    private static final String ACCOUNT_DELETED = "Account deleted!";
    private static final String EMAIL_ALREADY_EXISTS = "Email already exists!";
    private static final String MISSING_CREDENTIALS =
            "Bad request, email or password parameter is missing in POST request.";
    private static final String METHOD_NOT_SUPPORTED = "This request method is not supported.";

    private final ThreadLocal<UserAccount> createdUser = new ThreadLocal<>();

    @Test(groups = {"api", "smoke"},
            description = "POST /createAccount creates a user who can then log in via POST /verifyLogin")
    public void createdAccountShouldBeAbleToLogIn() {
        UserAccount user = TestDataUtils.newUser();

        AccountApiClient.createAccount(user)
                .then()
                .spec(ApiSpecs.respondedWith(201, AccountApiClient.USER_CREATED));
        createdUser.set(user);
        log.info("Created test account {} via API", user.email());

        AccountApiClient.verifyLogin(user.email(), user.password())
                .then()
                .spec(ApiSpecs.respondedWith(200, USER_EXISTS));
    }

    @Test(groups = {"api", "regression"},
            description = "POST /verifyLogin with the right email but a wrong password returns responseCode 404")
    public void verifyLoginWithWrongPasswordShouldReturnUserNotFound() {
        UserAccount user = givenRegisteredUser();

        AccountApiClient.verifyLogin(user.email(), user.password() + "-wrong")
                .then()
                .spec(ApiSpecs.rejectedWith(404, USER_NOT_FOUND));
    }

    @Test(groups = {"api", "regression"},
            description = "POST /verifyLogin for an email that was never registered returns responseCode 404")
    public void verifyLoginWithUnknownEmailShouldReturnUserNotFound() {
        // A fresh unique email is guaranteed not to exist, unlike a hard-coded "nobody@..." address.
        AccountApiClient.verifyLogin(TestDataUtils.uniqueEmail("qa.unknown"), "AnyPassword1!")
                .then()
                .spec(ApiSpecs.rejectedWith(404, USER_NOT_FOUND));
    }

    @Test(groups = {"api", "regression"},
            description = "POST /verifyLogin without the email parameter is rejected with responseCode 400")
    public void verifyLoginWithoutEmailShouldBeRejected() {
        given()
                .spec(ApiSpecs.request())
                .formParam("password", "AnyPassword1!")
                .when()
                .post(ApiEndpoints.VERIFY_LOGIN)
                .then()
                .spec(ApiSpecs.rejectedWith(400, MISSING_CREDENTIALS));
    }

    @Test(groups = {"api", "regression"},
            description = "DELETE /verifyLogin is rejected with responseCode 405")
    public void deleteToVerifyLoginShouldBeRejected() {
        CatalogApiClient.send("DELETE", ApiEndpoints.VERIFY_LOGIN)
                .then()
                .spec(ApiSpecs.rejectedWith(405, METHOD_NOT_SUPPORTED));
    }

    @Test(groups = {"api", "regression"},
            description = "POST /createAccount with an email that is already registered is rejected with responseCode 400")
    public void createAccountWithExistingEmailShouldBeRejected() {
        UserAccount existing = givenRegisteredUser();
        // Same email, everything else different: the email alone must make it a duplicate.
        UserAccount duplicate = TestDataUtils.newUser().withEmail(existing.email());

        AccountApiClient.createAccount(duplicate)
                .then()
                .spec(ApiSpecs.rejectedWith(400, EMAIL_ALREADY_EXISTS));

        // The rejected request must not have changed the original account's password.
        AccountApiClient.verifyLogin(existing.email(), existing.password())
                .then()
                .spec(ApiSpecs.respondedWith(200, USER_EXISTS));
    }

    @Test(groups = {"api", "smoke"},
            description = "DELETE /deleteAccount removes the user, who can no longer log in")
    public void deletedAccountShouldNoLongerLogIn() {
        UserAccount user = givenRegisteredUser();

        AccountApiClient.deleteAccount(user.email(), user.password())
                .then()
                .spec(ApiSpecs.respondedWith(200, ACCOUNT_DELETED));
        // Deleted by the test itself, so the clean-up has nothing left to do.
        createdUser.remove();

        AccountApiClient.verifyLogin(user.email(), user.password())
                .then()
                .spec(ApiSpecs.rejectedWith(404, USER_NOT_FOUND));
    }

    /**
     * Deletes the user created by the test, if any. A failed clean-up is logged, not thrown, so it
     * can never hide the real test result.
     */
    @AfterMethod(alwaysRun = true)
    public void deleteCreatedUser() {
        UserAccount user = createdUser.get();
        createdUser.remove();
        if (user == null) {
            return;
        }
        try {
            AccountApiClient.deleteAccount(user.email(), user.password())
                    .then()
                    .spec(ApiSpecs.respondedWith(200, ACCOUNT_DELETED));
            log.info("Deleted test account {} via API", user.email());
        } catch (AssertionError | RuntimeException e) {
            log.warn("Could not delete test account {}: {}", user.email(), e.getMessage());
        }
    }

    /**
     * Precondition step: a fresh user that exists on the server and is queued for clean-up.
     */
    private UserAccount givenRegisteredUser() {
        UserAccount user = TestDataUtils.newUser();
        AccountApiClient.registerUser(user);
        createdUser.set(user);
        log.info("Created test account {} via API", user.email());
        return user;
    }
}
