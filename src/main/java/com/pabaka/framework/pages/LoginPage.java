package com.pabaka.framework.pages;

import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * The "/login" page. On automationexercise.com it hosts two forms side by side:
 * "Login to your account" (existing users) and "New User Signup!" (first step of registration).
 * <p>
 * Locators use the site's {@code data-qa} attributes, which are stable test hooks
 * and do not change with styling.
 */
public class LoginPage extends BasePage {

    private static final String PATH = "/login";

    // Login form
    private final By loginHeading = By.cssSelector("div.login-form h2");
    private final By loginEmailInput = By.cssSelector("input[data-qa='login-email']");
    private final By loginPasswordInput = By.cssSelector("input[data-qa='login-password']");
    private final By loginButton = By.cssSelector("button[data-qa='login-button']");
    private final By loginErrorMessage = By.cssSelector("form[action='/login'] p");

    // Signup form
    private final By signupHeading = By.cssSelector("div.signup-form h2");
    private final By signupNameInput = By.cssSelector("input[data-qa='signup-name']");
    private final By signupEmailInput = By.cssSelector("input[data-qa='signup-email']");
    private final By signupButton = By.cssSelector("button[data-qa='signup-button']");
    private final By signupErrorMessage = By.cssSelector("form[action='/signup'] p");

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(loginHeading);
    }

    public String getLoginHeading() {
        return getText(loginHeading);
    }

    public String getSignupHeading() {
        return getText(signupHeading);
    }

    /**
     * Submits the login form. Use when the outcome is not known in advance
     * (e.g. negative tests); otherwise prefer {@link #loginAs(String, String)}.
     */
    public LoginPage submitLogin(String email, String password) {
        type(loginEmailInput, email);
        type(loginPasswordInput, password);
        click(loginButton);
        return this;
    }

    /**
     * Logs in with valid credentials and waits for the redirect to the home page.
     */
    public HomePage loginAs(String email, String password) {
        submitLogin(email, password);
        HomePage home = new HomePage();
        home.waitUntilLoggedIn();
        return home;
    }

    public String getLoginErrorMessage() {
        return getText(loginErrorMessage);
    }

    /**
     * Browser-native (HTML5 "required" / "type=email") validation message for the login email field.
     * An empty string means the field is valid. The form is never sent to the server when this is non-empty.
     */
    public String getLoginEmailValidationMessage() {
        return waitForVisible(loginEmailInput).getDomProperty("validationMessage");
    }

    /**
     * Submits the first step of registration. Use when the outcome is not known in advance
     * (e.g. an already-registered email); otherwise prefer {@link #signupAs(String, String)}.
     */
    public LoginPage startSignup(String name, String email) {
        type(signupNameInput, name);
        type(signupEmailInput, email);
        click(signupButton);
        return this;
    }

    /**
     * Submits name + email for a new user and waits for the account information form.
     */
    public SignupPage signupAs(String name, String email) {
        startSignup(name, email);
        return new SignupPage().waitUntilLoaded();
    }

    public String getSignupErrorMessage() {
        return getText(signupErrorMessage);
    }

    /**
     * Waits until the browser is on the login page, e.g. after a logout redirect.
     */
    public LoginPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(loginHeading);
        return this;
    }
}
