package com.pabaka.tests.ui;

import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.pages.AccountConfirmationPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.LoginPage;
import com.pabaka.framework.pages.SignupPage;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * End-to-end UI tests for user registration (signup -> account information -> account created).
 * <p>
 * Every test registers a brand-new user with a unique email and deletes it again, so the
 * tests are independent, repeatable and leave no data behind on the shared demo site.
 */
public class RegisterUserTest extends BaseTest {

    private static final String ACCOUNT_CREATED = "Account Created!";
    private static final String ACCOUNT_DELETED = "Account Deleted!";
    private static final String EMAIL_ALREADY_EXISTS = "Email Address already exist!";

    @Test(groups = {"smoke"},
            description = "New user can register, is logged in automatically, and can delete the account")
    public void registerNewUserAndDeleteAccount() {
        UserAccount user = TestDataUtils.newUser();

        SignupPage signupPage = new HomePage().goToSignupLogin().signupAs(user.name(), user.email());
        Assert.assertEquals(signupPage.getHeading(), "Enter Account Information");
        Assert.assertEquals(signupPage.getPrefilledName(), user.name(), "Name should carry over from step one");
        Assert.assertEquals(signupPage.getPrefilledEmail(), user.email(), "Email should carry over from step one");

        AccountConfirmationPage created = signupPage.createAccount(user);
        Assert.assertEquals(created.getHeading(), ACCOUNT_CREATED);

        HomePage home = created.clickContinue().waitUntilLoggedIn();
        Assert.assertEquals(home.getLoggedInUsername(), user.name(), "Header should greet the new user");

        AccountConfirmationPage deleted = home.deleteAccount();
        Assert.assertEquals(deleted.getHeading(), ACCOUNT_DELETED);
    }

    @Test(groups = {"regression"},
            description = "Signing up again with an already registered email shows an error")
    public void signupWithExistingEmailShouldShowError() {
        UserAccount user = TestDataUtils.newUser();
        LoginPage loginPage = new HomePage().goToSignupLogin()
                .signupAs(user.name(), user.email())
                .createAccount(user)
                .clickContinue()
                .waitUntilLoggedIn()
                .logout();

        loginPage.startSignup("Another Name", user.email());
        String error = loginPage.getSignupErrorMessage();
        // The rejected form re-renders the login/signup page (under the /signup URL).
        String signupHeading = loginPage.getSignupHeading();

        // Clean up before asserting, so a failed assertion does not leave the account behind.
        // (Week 5 replaces this UI cleanup with a deleteAccount API call in @AfterMethod.)
        String deletedHeading = loginPage.loginAs(user.email(), user.password()).deleteAccount().getHeading();

        Assert.assertEquals(error, EMAIL_ALREADY_EXISTS);
        Assert.assertEquals(signupHeading, "New User Signup!",
                "User should stay on the signup form, not reach account information");
        Assert.assertEquals(deletedHeading, ACCOUNT_DELETED, "Test account should be cleaned up");
    }
}
