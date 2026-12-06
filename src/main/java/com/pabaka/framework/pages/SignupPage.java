package com.pabaka.framework.pages;

import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;

/**
 * Second step of registration ("/signup"): the "Enter Account Information" form shown
 * after submitting name + email on the login page. Name and email are carried over
 * from the first step, so this page only fills the remaining details.
 */
public class SignupPage extends BasePage {

    private static final String PATH = "/signup";

    private final By heading = By.cssSelector("div.login-form h2.title b");
    private final By nameInput = By.cssSelector("input[data-qa='name']");
    private final By emailInput = By.cssSelector("input[data-qa='email']");
    private final By passwordInput = By.cssSelector("input[data-qa='password']");
    private final By daySelect = By.cssSelector("select[data-qa='days']");
    private final By monthSelect = By.cssSelector("select[data-qa='months']");
    private final By yearSelect = By.cssSelector("select[data-qa='years']");
    private final By newsletterCheckbox = By.id("newsletter");
    private final By specialOffersCheckbox = By.id("optin");
    private final By firstNameInput = By.cssSelector("input[data-qa='first_name']");
    private final By lastNameInput = By.cssSelector("input[data-qa='last_name']");
    private final By companyInput = By.cssSelector("input[data-qa='company']");
    private final By address1Input = By.cssSelector("input[data-qa='address']");
    private final By address2Input = By.cssSelector("input[data-qa='address2']");
    private final By countrySelect = By.cssSelector("select[data-qa='country']");
    private final By stateInput = By.cssSelector("input[data-qa='state']");
    private final By cityInput = By.cssSelector("input[data-qa='city']");
    private final By zipcodeInput = By.cssSelector("input[data-qa='zipcode']");
    private final By mobileNumberInput = By.cssSelector("input[data-qa='mobile_number']");
    private final By createAccountButton = By.cssSelector("button[data-qa='create-account']");

    /**
     * Radio buttons have no data-qa hook; their ids are stable (id_gender1 = Mr, id_gender2 = Mrs).
     */
    private By titleRadio(UserAccount.Title title) {
        return switch (title) {
            case MR -> By.id("id_gender1");
            case MRS -> By.id("id_gender2");
        };
    }

    public SignupPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(heading);
        return this;
    }

    public String getHeading() {
        return getText(heading);
    }

    /** Name carried over from the first signup step. */
    public String getPrefilledName() {
        return getValue(nameInput);
    }

    /** Email carried over from the first signup step (read-only on this form). */
    public String getPrefilledEmail() {
        return getValue(emailInput);
    }

    public SignupPage fillAccountInformation(UserAccount user) {
        setChecked(titleRadio(user.title()), true);
        type(passwordInput, user.password());

        selectByValue(daySelect, String.valueOf(user.dateOfBirth().getDayOfMonth()));
        selectByValue(monthSelect, String.valueOf(user.dateOfBirth().getMonthValue()));
        selectByValue(yearSelect, String.valueOf(user.dateOfBirth().getYear()));

        setChecked(newsletterCheckbox, user.newsletter());
        setChecked(specialOffersCheckbox, user.specialOffers());

        type(firstNameInput, user.firstName());
        type(lastNameInput, user.lastName());

        UserAccount.Address address = user.address();
        type(companyInput, address.company());
        type(address1Input, address.address1());
        type(address2Input, address.address2());
        selectByVisibleText(countrySelect, address.country());
        type(stateInput, address.state());
        type(cityInput, address.city());
        type(zipcodeInput, address.zipcode());
        type(mobileNumberInput, user.mobileNumber());
        return this;
    }

    public AccountConfirmationPage submitCreateAccount() {
        click(createAccountButton);
        return new AccountConfirmationPage().waitUntilLoaded();
    }

    /**
     * Convenience for tests that only need a registered user: fill everything and submit.
     */
    public AccountConfirmationPage createAccount(UserAccount user) {
        return fillAccountInformation(user).submitCreateAccount();
    }
}
