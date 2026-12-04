package com.pabaka.framework.utils;

import com.pabaka.framework.driver.DriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Captures browser screenshots into the {@code screenshots/} folder.
 * <p>
 * Capturing never throws: a missing driver or a crashed browser must not hide
 * the original test failure, so problems are logged and an empty result is returned.
 */
public final class ScreenshotUtil {

    private static final Logger LOG = LogManager.getLogger(ScreenshotUtil.class);
    private static final Path SCREENSHOT_DIR = Paths.get("screenshots");
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtil() {
    }

    /**
     * Saves a PNG of the current browser window.
     *
     * @param name a readable name, e.g. "LoginTest_invalidLogin"; unsafe characters are replaced
     * @return the saved file, or empty if no screenshot could be taken
     */
    public static Optional<Path> capture(String name) {
        if (!DriverManager.hasDriver()) {
            LOG.warn("No WebDriver on thread {}, skipping screenshot '{}'", Thread.currentThread().getName(), name);
            return Optional.empty();
        }
        WebDriver driver = DriverManager.getDriver();
        if (!(driver instanceof TakesScreenshot screenshotDriver)) {
            LOG.warn("Driver {} cannot take screenshots", driver.getClass().getSimpleName());
            return Optional.empty();
        }
        try {
            byte[] png = screenshotDriver.getScreenshotAs(OutputType.BYTES);
            Files.createDirectories(SCREENSHOT_DIR);
            Path target = SCREENSHOT_DIR.resolve(sanitize(name) + "_" + LocalDateTime.now().format(TIMESTAMP) + ".png");
            Files.write(target, png);
            LOG.info("Screenshot saved: {}", target.toAbsolutePath());
            return Optional.of(target);
        } catch (WebDriverException | IOException e) {
            LOG.error("Could not capture screenshot '{}': {}", name, e.getMessage());
            return Optional.empty();
        }
    }

    private static String sanitize(String name) {
        return name.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
