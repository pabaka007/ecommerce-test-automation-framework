package com.pabaka.tests.ui;

import com.pabaka.framework.models.ContactMessage;
import com.pabaka.framework.pages.ContactUsPage;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * UI tests for the "Contact Us" form: a native JavaScript confirm dialog and a file upload.
 * <p>
 * The attachment is a temporary file created by the test itself, so the tests need no binary
 * fixtures in the repository and work on a local browser and on Selenium Grid alike.
 */
public class ContactUsTest extends BaseTest {

    private static final String CONFIRM_DIALOG_TEXT = "Press OK to proceed!";
    private static final String SUCCESS_TEXT = "Success! Your details have been submitted successfully.";

    // Per-thread, because tests in this class run in parallel (parallel="methods").
    private final ThreadLocal<Path> attachment = new ThreadLocal<>();

    @AfterMethod(alwaysRun = true)
    public void deleteAttachment() throws IOException {
        Path file = attachment.get();
        attachment.remove();
        if (file != null) {
            Files.deleteIfExists(file);
        }
    }

    private Path createAttachment() {
        try {
            Path file = Files.createTempFile("contact-us-attachment-", ".txt");
            Files.writeString(file, "Order issue details attached by an automated test.", StandardCharsets.UTF_8);
            attachment.set(file);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create the test attachment", e);
        }
    }

    private static ContactMessage newMessage() {
        return new ContactMessage("QA Bot", TestDataUtils.uniqueEmail("contact"),
                "Question about my order", "Hello, this message was sent by an automated UI test. Please ignore.");
    }

    private ContactUsPage openContactUsPage() {
        return new HomePage().goToContactUs();
    }

    @Test(groups = {"smoke"}, description = "Contact form with a file attachment is sent after confirming the dialog")
    public void contactFormWithAttachmentShouldBeSubmitted() {
        Path file = createAttachment();
        ContactUsPage contactUs = openContactUsPage();
        Assert.assertEquals(contactUs.getHeading(), "Get In Touch");

        contactUs.fillForm(newMessage()).attachFile(file);
        Assert.assertEquals(contactUs.getAttachedFileName(), file.getFileName().toString(),
                "The browser should have accepted the attachment");

        String dialogText = contactUs.submitAndConfirm();

        Assert.assertEquals(dialogText, CONFIRM_DIALOG_TEXT, "Unexpected confirmation dialog text");
        Assert.assertEquals(contactUs.getSuccessMessage(), SUCCESS_TEXT);
    }

    @Test(groups = {"regression"}, description = "Cancelling the confirmation dialog keeps the form unsent and filled in")
    public void cancellingConfirmationShouldNotSendForm() {
        ContactMessage message = newMessage();
        ContactUsPage contactUs = openContactUsPage().fillForm(message);

        String dialogText = contactUs.submitAndDismiss();

        Assert.assertEquals(dialogText, CONFIRM_DIALOG_TEXT, "Unexpected confirmation dialog text");
        Assert.assertFalse(contactUs.isSuccessMessageShown(), "Form must not be sent when the dialog is cancelled");
        Assert.assertTrue(contactUs.isLoaded(), "User should stay on the Contact Us page");
        Assert.assertEquals(contactUs.getEnteredValues(), message, "Entered values should be kept after cancelling");
    }

    @Test(groups = {"regression"}, description = "'Home' button after a sent message leads back to the home page")
    public void homeButtonAfterSubmitShouldReturnToHomePage() {
        ContactUsPage contactUs = openContactUsPage().fillForm(newMessage());
        contactUs.submitAndConfirm();

        HomePage home = contactUs.goBackHome();

        Assert.assertTrue(home.isLoaded(), "Home page should be shown");
        Assert.assertEquals(home.getTitle(), "Automation Exercise", "Unexpected page title");
    }
}
