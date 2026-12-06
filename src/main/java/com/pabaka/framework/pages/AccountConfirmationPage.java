package com.pabaka.framework.pages;

import org.openqa.selenium.By;

/**
 * The confirmation screens shown after creating ("/account_created") or deleting
 * ("/delete_account") an account. Both share the same layout: a heading
 * ("Account Created!" / "Account Deleted!") and a Continue button back to the home page,
 * so one page object covers both instead of two near-identical classes.
 */
public class AccountConfirmationPage extends BasePage {

    private final By heading = By.cssSelector("h2[data-qa='account-created'], h2[data-qa='account-deleted']");
    private final By continueButton = By.cssSelector("a[data-qa='continue-button']");

    public AccountConfirmationPage waitUntilLoaded() {
        waitForVisible(heading);
        return this;
    }

    public String getHeading() {
        return getText(heading);
    }

    public HomePage clickContinue() {
        click(continueButton);
        return new HomePage();
    }
}
