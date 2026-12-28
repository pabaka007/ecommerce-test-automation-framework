package com.pabaka.framework.downloads;

import com.pabaka.framework.driver.DriverManager;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Downloads a file exactly as the logged-in browser would, but over HTTP instead of through the browser.
 * <p>
 * Clicking a download link makes the browser save the file into its own downloads folder. That folder is on
 * the machine running the browser, which on Selenium Grid is a Docker node the test cannot read, and the test
 * would have to configure a download directory per browser and poll it until the file is complete. Instead,
 * this class copies the current browser session (its cookies and its {@code User-Agent}) into a
 * REST Assured request for the link's URL. The server sees the same logged-in user, and the test gets the
 * bytes and headers in memory, identically for local browsers and for the Grid, with nothing to clean up.
 * <p>
 * What this does not test is the browser's own save dialog, which is browser behaviour rather than the
 * application's; the application's part (the right file, for the right user, offered as a download) is
 * fully covered.
 * <p>
 * Cookies are read for the page the browser is currently on, so call this while the browser is on the same
 * site as the download URL (e.g. on the page that shows the link). The session cookie is never logged.
 */
public final class BrowserSessionDownloader {

    private static final Logger LOG = LogManager.getLogger(BrowserSessionDownloader.class);

    private BrowserSessionDownloader() {
    }

    /**
     * GETs {@code url} with this thread's browser session and returns the response as a file.
     * Redirects are followed, so an expired session shows up as a non-attachment (e.g. the login page),
     * which the caller's assertions on {@link DownloadedFile#isAttachment()} catch.
     */
    public static DownloadedFile download(String url) {
        WebDriver driver = DriverManager.getDriver();
        Map<String, String> cookies = new LinkedHashMap<>();
        for (Cookie cookie : driver.manage().getCookies()) {
            cookies.put(cookie.getName(), cookie.getValue());
        }
        String userAgent = String.valueOf(((JavascriptExecutor) driver).executeScript("return navigator.userAgent;"));

        Response response = RestAssured.given()
                .cookies(cookies)
                .header("User-Agent", userAgent)
                .when()
                .get(url);

        DownloadedFile file = new DownloadedFile(url, response.getStatusCode(), response.getContentType(),
                response.getHeader("Content-Disposition"), response.asByteArray());
        LOG.info("Downloaded {} with the browser session ({} cookies)", file, cookies.size());
        return file;
    }
}
