package com.pabaka.tests.base;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.driver.BrowserType;
import com.pabaka.framework.driver.DriverFactory;
import com.pabaka.framework.driver.DriverManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Starts a fresh browser before each test and closes it afterwards.
 * The browser can come from testng.xml (parameter "browser") or from config / -Dbrowser.
 */
public abstract class BaseTest {

    protected final Logger log = LogManager.getLogger(getClass());

    @BeforeMethod(alwaysRun = true)
    @Parameters("browser")
    public void setUp(@Optional String browserParam, Method method) {
        String browserName = browserParam != null ? browserParam : ConfigReader.get("browser");
        boolean headless = ConfigReader.getBoolean("headless");
        log.info("Starting test '{}' on {} (headless={})", method.getName(), browserName, headless);

        WebDriver driver = DriverFactory.create(BrowserType.from(browserName), headless);
        driver.manage().timeouts()
                .implicitlyWait(Duration.ofSeconds(ConfigReader.getInt("implicit.wait.seconds")))
                .pageLoadTimeout(Duration.ofSeconds(ConfigReader.getInt("page.load.timeout.seconds")));
        DriverManager.setDriver(driver);

        driver.get(ConfigReader.get("base.url"));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(Method method) {
        log.info("Finished test '{}'", method.getName());
        DriverManager.quitDriver();
    }
}
