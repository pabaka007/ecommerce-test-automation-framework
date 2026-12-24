package com.pabaka.framework.pages;

import com.pabaka.framework.models.ContactMessage;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The "/contact_us" page: a "Get In Touch" form with an optional file attachment.
 * <p>
 * Submitting the form opens a native JavaScript {@code confirm()} dialog ("Press OK to proceed!").
 * The form is only sent when the dialog is accepted, so the page object exposes both outcomes:
 * {@link #submitAndConfirm()} and {@link #submitAndDismiss()}. Selenium cannot interact with the page
 * while the dialog is open, so it is always closed before the method returns.
 */
public class ContactUsPage extends BasePage {

    private static final String PATH = "/contact_us";

    private final By heading = By.cssSelector("div.contact-form h2.title");
    private final By nameInput = By.cssSelector("input[data-qa='name']");
    private final By emailInput = By.cssSelector("input[data-qa='email']");
    private final By subjectInput = By.cssSelector("input[data-qa='subject']");
    private final By messageInput = By.cssSelector("textarea[data-qa='message']");
    private final By fileInput = By.cssSelector("input[name='upload_file']");
    private final By submitButton = By.cssSelector("input[data-qa='submit-button']");
    private final By successMessage = By.cssSelector("div.contact-form div.status.alert-success");
    private final By homeButton = By.cssSelector("div.contact-form a.btn-success");

    public boolean isLoaded() {
        return driver.getCurrentUrl().contains(PATH) && isDisplayed(heading);
    }

    public ContactUsPage waitUntilLoaded() {
        WaitUtils.waitForUrlContains(PATH);
        waitForVisible(heading);
        return this;
    }

    public String getHeading() {
        return getText(heading);
    }

    public ContactUsPage fillForm(ContactMessage contact) {
        type(nameInput, contact.name());
        type(emailInput, contact.email());
        type(subjectInput, contact.subject());
        type(messageInput, contact.message());
        return this;
    }

    /**
     * Attaches a file the way a user picking it in the file dialog would: by sending its absolute
     * path to the {@code <input type="file">}. Clicking the input would open an OS dialog that
     * WebDriver cannot control. On Selenium Grid the file is uploaded to the node first, through the
     * {@code LocalFileDetector} that {@code DriverFactory} sets on every remote session.
     */
    public ContactUsPage attachFile(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Attachment does not exist or is not a file: " + file);
        }
        // The input is styled by the site, so wait for presence rather than visibility.
        WaitUtils.waitForPresence(fileInput).sendKeys(file.toAbsolutePath().toString());
        return this;
    }

    /**
     * File name the browser has accepted for upload (the {@code files[0].name} of the input),
     * or an empty string when nothing is attached.
     */
    public String getAttachedFileName() {
        String value = WaitUtils.waitForPresence(fileInput).getDomProperty("value");
        if (value == null || value.isEmpty()) {
            return "";
        }
        // Browsers report "C:\fakepath\<name>" for security reasons; keep only the name.
        return value.substring(Math.max(value.lastIndexOf('\\'), value.lastIndexOf('/')) + 1);
    }

    /**
     * Clicks Submit, accepts the confirmation dialog and waits for the success message.
     *
     * @return the text of the confirmation dialog, so the test can check it
     */
    public String submitAndConfirm() {
        Alert confirm = clickSubmitAndWaitForDialog();
        String dialogText = confirm.getText();
        confirm.accept();
        waitForVisible(successMessage);
        return dialogText;
    }

    /**
     * Clicks Submit and cancels the confirmation dialog, which keeps the form unsent.
     *
     * @return the text of the confirmation dialog
     */
    public String submitAndDismiss() {
        Alert confirm = clickSubmitAndWaitForDialog();
        String dialogText = confirm.getText();
        confirm.dismiss();
        return dialogText;
    }

    private Alert clickSubmitAndWaitForDialog() {
        click(submitButton);
        return WaitUtils.waitForAlert();
    }

    public String getSuccessMessage() {
        return getText(successMessage);
    }

    /**
     * Checks for the success message without waiting, for negative checks right after a cancelled
     * submit (the dialog is synchronous, so a sent form would already have navigated away).
     */
    public boolean isSuccessMessageShown() {
        return driver.findElements(successMessage).stream().anyMatch(WebElement::isDisplayed);
    }

    /**
     * Current values of the form's text fields, e.g. to check nothing was lost after a cancelled submit.
     */
    public ContactMessage getEnteredValues() {
        return new ContactMessage(getValue(nameInput), getValue(emailInput), getValue(subjectInput),
                getValue(messageInput));
    }

    /**
     * The "Home" button shown under the success message.
     */
    public HomePage goBackHome() {
        click(homeButton);
        HomePage home = new HomePage();
        WaitUtils.waitForTitleIs("Automation Exercise");
        return home;
    }
}
