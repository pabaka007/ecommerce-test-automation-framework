package com.pabaka.tests.ui;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.LoginPage;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.UUID;

/**
 * UI tests for the login form on /login.
 * <p>
 * The positive scenario needs a registered account. Credentials are never committed:
 * pass them at runtime, e.g. {@code -Dtest.user.email=... -Dtest.user.password=...}
 * (in CI they come from repository secrets). Without them the test is skipped, not failed.
 */
public class LoginTest extends BaseTest {

    private static final String INVALID_CREDENTIALS_ERROR = "Your email or password is incorrect!";

    private LoginPage openLoginPage() {
        return new HomePage().goToSignupLogin();
    }

    @Test(groups = {"smoke"}, description = "Login page shows both the login and the new-user signup forms")
    public void loginPageShouldShowLoginAndSignupForms() {
        LoginPage loginPage = openLoginPage();

        Assert.assertTrue(loginPage.isLoaded(), "Login page should be loaded");
        Assert.assertEquals(loginPage.getLoginHeading(), "Login to your account");
        Assert.assertEquals(loginPage.getSignupHeading(), "New User Signup!");
    }

    @DataProvider(name = "invalidCredentials")
    public Object[][] invalidCredentials() {
        // Random addresses so the accounts can never exist, regardless of what other runs registered.
        String suffix = UUID.randomUUID().toString();
        return new Object[][]{
                {"not.registered." + suffix + "@example.com", "SomePassword123"},
                {"QA+" + suffix.toUpperCase() + "@Example.com", "x"},
        };
    }

    @Test(dataProvider = "invalidCredentials", groups = {"regression"},
            description = "Login with unregistered email / wrong password shows an error and stays on /login")
    public void loginWithInvalidCredentialsShouldShowError(String email, String password) {
        LoginPage loginPage = openLoginPage().submitLogin(email, password);

        Assert.assertEquals(loginPage.getLoginErrorMessage(), INVALID_CREDENTIALS_ERROR);
        Assert.assertTrue(loginPage.isLoaded(), "User should remain on the login page");
    }

    @Test(groups = {"regression"},
            description = "Empty email is blocked by browser validation before reaching the server")
    public void loginWithEmptyEmailShouldBeBlockedByBrowserValidation() {
        LoginPage loginPage = openLoginPage().submitLogin("", "SomePassword123");

        Assert.assertFalse(loginPage.getLoginEmailValidationMessage().isEmpty(),
                "Email field should report a 'required' validation message");
        Assert.assertTrue(loginPage.isLoaded(), "Form must not be submitted with an empty email");
    }

    @Test(groups = {"smoke"}, description = "Registered user can log in and log out")
    public void loginWithValidCredentialsAndLogout() {
        String email = ConfigReader.getOptional("test.user.email")
                .orElseThrow(() -> new SkipException("test.user.email not provided"));
        String password = ConfigReader.getOptional("test.user.password")
                .orElseThrow(() -> new SkipException("test.user.password not provided"));

        HomePage home = openLoginPage().loginAs(email, password);
        Assert.assertTrue(home.isUserLoggedIn(), "'Logged in as' should be shown after login");
        Assert.assertFalse(home.getLoggedInUsername().isEmpty(), "Logged-in username should be displayed");

        LoginPage loginPage = home.logout();
        Assert.assertTrue(loginPage.isLoaded(), "Logout should redirect to the login page");
    }
}
