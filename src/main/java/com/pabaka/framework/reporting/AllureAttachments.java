package com.pabaka.framework.reporting;

import com.pabaka.framework.downloads.DownloadedFile;
import com.pabaka.framework.driver.DriverManager;
import io.qameta.allure.Allure;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Adds failure evidence to the Allure test case that is currently running on this thread.
 * <p>
 * Like {@code ScreenshotUtil}, nothing here ever throws: evidence is a bonus, and a crashed browser or a
 * full disk must not replace the real assertion error in the report. Problems are logged and skipped.
 * <p>
 * Attachments go to whatever Allure considers the current test on this thread, so they must be added
 * while the test is still open, i.e. before {@code onTestFailure} (see {@code TestListener}).
 */
public final class AllureAttachments {

    private static final Logger LOG = LogManager.getLogger(AllureAttachments.class);

    private AllureAttachments() {
    }

    /**
     * Attaches an already saved PNG, so the report and the {@code screenshots/} folder show the same image.
     */
    public static void screenshot(String name, Path png) {
        try {
            attach(name, "image/png", "png", Files.readAllBytes(png));
        } catch (IOException e) {
            LOG.warn("Could not read screenshot {} for the Allure report: {}", png, e.getMessage());
        }
    }

    /**
     * Attaches the URL and HTML of the page the browser was on, which often explains a failure faster than
     * the screenshot (hidden elements, an error banner below the fold, a redirect). No-op for browser-free tests.
     */
    public static void currentPage() {
        if (!DriverManager.hasDriver()) {
            return;
        }
        try {
            WebDriver driver = DriverManager.getDriver();
            attach("Page URL", "text/plain", "txt", String.valueOf(driver.getCurrentUrl()));
            attach("Page source", "text/html", "html", String.valueOf(driver.getPageSource()));
        } catch (WebDriverException e) {
            LOG.warn("Could not read the current page for the Allure report: {}", e.getMessage());
        }
    }

    /**
     * Attaches a file the test downloaded (e.g. an order invoice), so the report shows what the server
     * actually sent. Only the body is attached, never the request, so the browser's session cookie used
     * to fetch it stays out of the report.
     */
    public static void downloadedFile(DownloadedFile file) {
        String fileName = file.fileName().orElse("download");
        int dot = fileName.lastIndexOf('.');
        String extension = dot > 0 && dot < fileName.length() - 1 ? fileName.substring(dot + 1) : "bin";
        String type = file.contentType().isBlank()
                ? "application/octet-stream"
                : file.contentType().split(";", 2)[0].trim();
        attach("Downloaded file: " + fileName, type, extension, file.content());
    }

    private static void attach(String name, String type, String extension, String content) {
        attach(name, type, extension, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void attach(String name, String type, String extension, byte[] content) {
        try {
            Allure.getLifecycle().addAttachment(name, type, extension, content);
        } catch (RuntimeException e) {
            // e.g. AllureResultsWriteException when the results directory is not writable
            LOG.warn("Could not add attachment '{}' to the Allure report: {}", name, e.getMessage());
        }
    }
}
