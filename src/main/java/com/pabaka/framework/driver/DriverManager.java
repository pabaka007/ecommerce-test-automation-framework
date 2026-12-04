package com.pabaka.framework.driver;

import org.openqa.selenium.WebDriver;

/**
 * Holds one WebDriver per thread so tests can run in parallel safely.
 */
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("WebDriver not initialised for thread "
                    + Thread.currentThread().getName());
        }
        return driver;
    }

    /**
     * True when the current thread has a browser, e.g. false inside API-only tests.
     */
    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    public static void setDriver(WebDriver driver) {
        DRIVER.set(driver);
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER.remove();
            }
        }
    }
}
