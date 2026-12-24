package com.pabaka.framework.driver;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.URL;

/**
 * Creates WebDriver instances, either on this machine or on a Selenium Grid.
 * <p>
 * Both paths share the same browser options ({@link #optionsFor}), so a test behaves the same
 * whether its browser runs locally or in a grid container; only where the session starts differs.
 * Locally, Selenium Manager (built into Selenium 4.6+) downloads the matching driver binary
 * automatically, so no WebDriverManager is needed. On a grid, the hub picks a node by the
 * options' browser name, so no driver binary is needed on the test machine at all.
 */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    private static final String WINDOW_SIZE = "--window-size=1920,1080";

    private DriverFactory() {
    }

    /**
     * Starts a browser on this machine.
     */
    public static WebDriver createLocal(BrowserType browser, boolean headless) {
        return switch (browser) {
            case CHROME -> new ChromeDriver(chromeOptions(headless));
            case FIREFOX -> new FirefoxDriver(firefoxOptions(headless));
            case EDGE -> new EdgeDriver(edgeOptions(headless));
        };
    }

    /**
     * Starts a browser on the Selenium Grid at {@code gridUrl}, e.g. the docker-compose grid on
     * {@code http://localhost:4444}.
     *
     * @throws IllegalStateException if the grid cannot be reached or cannot provide this browser,
     *                               with the grid address and a hint, instead of Selenium's raw stack trace
     */
    public static WebDriver createRemote(BrowserType browser, boolean headless, URL gridUrl) {
        Capabilities options = optionsFor(browser, headless);
        try {
            RemoteWebDriver driver = new RemoteWebDriver(gridUrl, options);
            // File uploads: sendKeys(path) on an <input type="file"> names a file on THIS machine, which the
            // grid node can't see. The detector zips the file and uploads it to the node first, so upload
            // tests work unchanged on the grid.
            driver.setFileDetector(new LocalFileDetector());
            LOG.info("Started {} session {} on Selenium Grid {}", options.getBrowserName(), driver.getSessionId(), gridUrl);
            return driver;
        } catch (WebDriverException e) {
            throw new IllegalStateException("Could not start a " + options.getBrowserName()
                    + " session on Selenium Grid at " + gridUrl + ". Is the grid running and does it have a "
                    + options.getBrowserName() + " node? Start it with 'docker compose up -d --wait', "
                    + "or leave " + GridUrl.CONFIG_KEY + " blank to run browsers locally.", e);
        }
    }

    /**
     * The options every session of this browser starts with, locally or on a grid. Public so the
     * settings can be checked by unit tests without starting a browser.
     */
    public static Capabilities optionsFor(BrowserType browser, boolean headless) {
        return switch (browser) {
            case CHROME -> chromeOptions(headless);
            case FIREFOX -> firefoxOptions(headless);
            case EDGE -> edgeOptions(headless);
        };
    }

    private static ChromeOptions chromeOptions(boolean headless) {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-notifications", WINDOW_SIZE);
        if (headless) {
            options.addArguments("--headless=new");
        }
        return options;
    }

    private static FirefoxOptions firefoxOptions(boolean headless) {
        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless");
        }
        return options;
    }

    private static EdgeOptions edgeOptions(boolean headless) {
        EdgeOptions options = new EdgeOptions();
        options.addArguments(WINDOW_SIZE);
        if (headless) {
            options.addArguments("--headless=new");
        }
        return options;
    }
}
