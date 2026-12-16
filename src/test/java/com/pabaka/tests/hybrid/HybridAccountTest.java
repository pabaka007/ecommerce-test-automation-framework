package com.pabaka.tests.hybrid;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.pages.AccountConfirmationPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.LoginPage;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseHybridTest;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Hybrid API + UI tests for the user account: each test crosses the boundary between the two
 * layers, proving they share one source of truth.
 * <ul>
 *   <li>API → UI: a user created or changed through the API is what the website shows.</li>
 *   <li>UI → API: an account deleted on the website is gone for the API too.</li>
 * </ul>
 * Setup goes through the API on purpose: the signup form is already covered by
 * {@code RegisterUserTest}, so repeating it here would only add run time and failure points that
 * have nothing to do with what these tests check.
 */
public class HybridAccountTest extends BaseHybridTest {

    private static final String ACCOUNT_DELETED = "Account Deleted!";
    private static final String INVALID_CREDENTIALS_ERROR = "Your email or password is incorrect!";

    @Test(groups = {"hybrid", "smoke"},
            description = "User created via POST /createAccount can log in and out through the UI")
    public void userCreatedViaApiShouldLogInViaUi() {
        UserAccount user = givenUserRegisteredViaApi();

        HomePage home = logInViaUi(user);
        Assert.assertEquals(home.getLoggedInUsername(), user.name(),
                "Header should greet the user created through the API");

        LoginPage loginPage = home.logout();
        Assert.assertTrue(loginPage.isLoaded(), "Logout should redirect to the login page");
    }

    @Test(groups = {"hybrid", "regression"},
            description = "Name changed via PUT /updateAccount is shown in the UI header after login")
    public void profileUpdatedViaApiShouldBeShownInUi() {
        UserAccount original = givenUserRegisteredViaApi();
        UserAccount updated = TestDataUtils.updatedProfileOf(original);
        Assert.assertNotEquals(updated.name(), original.name(), "Test data must actually change the name");

        AccountApiClient.updateAccount(updated)
                .then()
                .spec(ApiSpecs.respondedWith(200, AccountApiClient.USER_UPDATED));
        trackForCleanup(updated);

        HomePage home = logInViaUi(updated);
        Assert.assertEquals(home.getLoggedInUsername(), updated.name(),
                "UI should read the profile the API wrote, not a stale copy");
    }

    @Test(groups = {"hybrid", "regression"},
            description = "Account deleted through the UI no longer exists for POST /verifyLogin")
    public void accountDeletedViaUiShouldBeGoneFromApi() {
        UserAccount user = givenUserRegisteredViaApi();

        AccountConfirmationPage deleted = logInViaUi(user).deleteAccount();
        Assert.assertEquals(deleted.getHeading(), ACCOUNT_DELETED);
        // Only now is it certain the account is gone; untracking earlier would leak it on failure.
        untrack();

        AccountApiClient.verifyLogin(user.email(), user.password())
                .then()
                .spec(ApiSpecs.rejectedWith(404, AccountApiClient.USER_NOT_FOUND));
    }

    @Test(groups = {"hybrid", "regression"},
            description = "Account deleted via DELETE /deleteAccount can no longer log in through the UI")
    public void accountDeletedViaApiShouldNotLogInViaUi() {
        UserAccount user = givenUserRegisteredViaApi();

        AccountApiClient.deleteAccount(user.email(), user.password())
                .then()
                .spec(ApiSpecs.respondedWith(200, AccountApiClient.ACCOUNT_DELETED));
        untrack();

        LoginPage loginPage = new HomePage().goToSignupLogin().submitLogin(user.email(), user.password());
        Assert.assertEquals(loginPage.getLoginErrorMessage(), INVALID_CREDENTIALS_ERROR);
        Assert.assertTrue(loginPage.isLoaded(), "User should remain on the login page");
    }
}
