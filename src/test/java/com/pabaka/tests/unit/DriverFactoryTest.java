package com.pabaka.tests.unit;

import com.pabaka.framework.driver.BrowserType;
import com.pabaka.framework.driver.DriverFactory;
import com.pabaka.framework.driver.GridUrl;
import com.pabaka.framework.retry.NoRetry;
import org.openqa.selenium.Capabilities;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.net.URI;
import java.net.URL;
import java.util.Optional;

/**
 * Browser-free checks for choosing where a browser runs (local vs Selenium Grid) and what it starts with.
 * <p>
 * The grid routes a session to a node purely by the requested browser name, so a wrong name would send
 * every Edge test to a node that does not exist; these tests pin the names and the headless switch
 * without starting a browser or a grid.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class DriverFactoryTest {

    // ---------- grid.url parsing ----------

    @Test(groups = {"unit"}, description = "No grid URL (absent or blank) means browsers start locally")
    public void blankGridUrlMeansLocal() {
        Assert.assertTrue(GridUrl.parse(null).isEmpty());
        Assert.assertTrue(GridUrl.parse("").isEmpty());
        Assert.assertTrue(GridUrl.parse("   ").isEmpty());
    }

    @DataProvider(name = "validGridUrls")
    public Object[][] validGridUrls() {
        return new Object[][]{
                {"http://localhost:4444", "localhost", 4444},
                {"  http://localhost:4444/  ", "localhost", 4444},
                {"https://grid.example.com/wd/hub", "grid.example.com", -1},
                {"HTTP://selenium-hub:4444", "selenium-hub", 4444},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "validGridUrls",
            description = "A valid http(s) grid address is accepted as-is (surrounding spaces trimmed)")
    public void validGridUrlIsAccepted(String raw, String expectedHost, int expectedPort) {
        Optional<URL> url = GridUrl.parse(raw);

        Assert.assertTrue(url.isPresent(), raw);
        Assert.assertEquals(url.get().getHost(), expectedHost);
        Assert.assertEquals(url.get().getPort(), expectedPort);
    }

    @DataProvider(name = "invalidGridUrls")
    public Object[][] invalidGridUrls() {
        return new Object[][]{
                {"localhost:4444"},          // scheme missing: parsed as scheme "localhost"
                {"selenium-hub"},            // no scheme, no host
                {"ftp://localhost:4444"},    // wrong protocol
                {"http://"},                 // no host at all
                {"http://my_grid:4444"},     // underscore makes the host name invalid
                {"http://local host:4444"},  // space inside the URL
        };
    }

    @Test(groups = {"unit"}, dataProvider = "invalidGridUrls",
            description = "A mistyped grid address fails fast with the key name and an example, not a connection error")
    public void invalidGridUrlFailsWithClearMessage(String raw) {
        IllegalArgumentException error = Assert.expectThrows(IllegalArgumentException.class, () -> GridUrl.parse(raw));

        Assert.assertTrue(error.getMessage().contains(GridUrl.CONFIG_KEY), error.getMessage());
        Assert.assertTrue(error.getMessage().contains(raw.trim()), error.getMessage());
        Assert.assertTrue(error.getMessage().contains("http://localhost:4444"), error.getMessage());
    }

    // ---------- browser options (shared by local and grid sessions) ----------

    @DataProvider(name = "browserNames")
    public Object[][] browserNames() {
        return new Object[][]{
                {BrowserType.CHROME, "chrome"},
                {BrowserType.FIREFOX, "firefox"},
                {BrowserType.EDGE, "MicrosoftEdge"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "browserNames",
            description = "Options request the W3C browser name the grid uses to pick a node")
    public void optionsRequestTheRightBrowser(BrowserType browser, String expectedBrowserName) {
        Assert.assertEquals(DriverFactory.optionsFor(browser, true).getBrowserName(), expectedBrowserName);
        Assert.assertEquals(DriverFactory.optionsFor(browser, false).getBrowserName(), expectedBrowserName);
    }

    @DataProvider(name = "headlessFlags")
    public Object[][] headlessFlags() {
        return new Object[][]{
                {BrowserType.CHROME, "--headless=new"},
                {BrowserType.FIREFOX, "-headless"},
                {BrowserType.EDGE, "--headless=new"},
        };
    }

    @Test(groups = {"unit"}, dataProvider = "headlessFlags",
            description = "The headless setting is honoured for every browser, and only when asked for")
    public void headlessFlagFollowsConfig(BrowserType browser, String headlessFlag) {
        Assert.assertTrue(serialized(DriverFactory.optionsFor(browser, true)).contains(headlessFlag),
                browser + " should start headless");
        Assert.assertFalse(serialized(DriverFactory.optionsFor(browser, false)).contains(headlessFlag),
                browser + " should start with a visible window");
    }

    @Test(groups = {"unit"}, description = "Chromium browsers get a full-HD window, so layouts match local and grid runs")
    public void chromiumBrowsersUseFullHdWindow() {
        Assert.assertTrue(serialized(DriverFactory.optionsFor(BrowserType.CHROME, true)).contains("--window-size=1920,1080"));
        Assert.assertTrue(serialized(DriverFactory.optionsFor(BrowserType.EDGE, true)).contains("--window-size=1920,1080"));
    }

    // ---------- remote session errors ----------

    @Test(groups = {"unit"},
            description = "An unreachable grid fails with the grid address and how to start it, not a raw Selenium trace")
    public void unreachableGridFailsWithHint() throws Exception {
        // Port 1 is never a Selenium Grid: the connection is refused immediately, no network needed.
        URL nowhere = URI.create("http://127.0.0.1:1").toURL();

        IllegalStateException error = Assert.expectThrows(IllegalStateException.class,
                () -> DriverFactory.createRemote(BrowserType.CHROME, true, nowhere));

        Assert.assertTrue(error.getMessage().contains("http://127.0.0.1:1"), error.getMessage());
        Assert.assertTrue(error.getMessage().contains("docker compose up"), error.getMessage());
        Assert.assertNotNull(error.getCause(), "Selenium's original error must be kept as the cause");
    }

    /**
     * Flattens the options (including the nested goog:/moz:/ms: browser sections and their argument lists)
     * into text, so a test can check a flag without depending on each browser's internal option layout.
     */
    private static String serialized(Capabilities options) {
        return options.asMap().toString();
    }
}
