package com.pabaka.tests.unit;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.reporting.AllureEnvironment;
import com.pabaka.framework.retry.NoRetry;
import com.pabaka.framework.utils.TestDataUtils;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Browser-free checks for the Allure "Environment" file.
 * <p>
 * Allure parses {@code environment.properties} with {@link Properties#load}, so every test reads the written
 * file back the same way: what these tests see is exactly what the report will show.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class AllureEnvironmentTest {

    private Path tempDir;

    @BeforeMethod(alwaysRun = true)
    public void createTempDir() throws IOException {
        tempDir = Files.createTempDirectory("allure-env-test");
    }

    @AfterMethod(alwaysRun = true)
    public void deleteTempDir() throws IOException {
        try (Stream<Path> paths = Files.walk(tempDir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    @Test(groups = {"unit"}, description = "Values Allure reads back are exactly the values written, in map order")
    public void writtenEnvironmentRoundTripsThroughPropertiesLoad() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("Base.URL", "https://automationexercise.com");
        entries.put("Execution", "Selenium Grid http://localhost:4444");
        entries.put("Query", "a=b:c");
        entries.put("Headless", "true");

        Path file = AllureEnvironment.write(tempDir, entries);

        Assert.assertEquals(file, tempDir.resolve(AllureEnvironment.FILE_NAME));
        Assert.assertEquals(load(file), asProperties(entries));
        Assert.assertEquals(Files.readAllLines(file, StandardCharsets.UTF_8), List.of(
                "Base.URL=https://automationexercise.com",
                "Execution=Selenium Grid http://localhost:4444",
                "Query=a=b:c",
                "Headless=true"), "Readable lines in the order given");
    }

    @Test(groups = {"unit"},
            description = "Backslashes survive and line breaks can't split a value into a fake extra entry")
    public void specialCharactersInValuesAreEscaped() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("Path", "C:\\work\\allure");
        entries.put("Multiline", "first line\nInjected=value\r\nlast");
        entries.put("Missing", null);

        Properties loaded = load(AllureEnvironment.write(tempDir, entries));

        Assert.assertEquals(loaded.getProperty("Path"), "C:\\work\\allure");
        Assert.assertEquals(loaded.getProperty("Multiline"), "first line Injected=value last");
        Assert.assertEquals(loaded.getProperty("Missing"), "");
        Assert.assertEquals(loaded.size(), 3, "No extra keys from line breaks: " + loaded);
    }

    @Test(groups = {"unit"}, description = "Missing results directory is created and an older file is replaced")
    public void writeCreatesDirectoryAndReplacesOldFile() throws IOException {
        Path resultsDir = tempDir.resolve("target").resolve("allure-results");

        AllureEnvironment.write(resultsDir, Map.of("Browser.Default", "firefox", "Stale", "yes"));
        Properties loaded = load(AllureEnvironment.write(resultsDir, Map.of("Browser.Default", "chrome")));

        Assert.assertEquals(loaded.getProperty("Browser.Default"), "chrome");
        Assert.assertNull(loaded.getProperty("Stale"), "Entries from an earlier run must not linger");
    }

    @Test(groups = {"unit"}, expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = ".*'Base URL'.*",
            description = "A key Allure would show mangled (here: with a space) is rejected, naming the key")
    public void keyWithSpacesIsRejected() throws IOException {
        AllureEnvironment.write(tempDir, Map.of("Base URL", "https://automationexercise.com"));
    }

    @Test(groups = {"unit"}, description = "The report shows the effective config of this run, seed included")
    public void environmentFromConfigReflectsEffectiveSettings() {
        Map<String, String> env = AllureEnvironment.fromConfig();

        Assert.assertEquals(env.get("Base.URL"), ConfigReader.get("base.url"));
        Assert.assertEquals(env.get("API.Base.URL"), ConfigReader.get("api.base.url"));
        Assert.assertEquals(env.get("Browser.Default"), ConfigReader.get("browser"));
        Assert.assertEquals(env.get("Retry.Max.Count"), ConfigReader.get("retry.max.count"));
        Assert.assertEquals(env.get("Test.Data.Seed"), String.valueOf(TestDataUtils.baseSeed()),
                "Seed in the report must be the one that replays this run's data");
        Assert.assertTrue(env.get("Execution").equals("Local browsers") || env.get("Execution").startsWith(
                "Selenium Grid http"), "Execution should name where browsers run: " + env.get("Execution"));
        env.values().forEach(value -> Assert.assertNotNull(value, "No empty entries in " + env));
    }

    private static Properties load(Path file) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static Properties asProperties(Map<String, String> entries) {
        Properties properties = new Properties();
        properties.putAll(entries);
        return properties;
    }
}
