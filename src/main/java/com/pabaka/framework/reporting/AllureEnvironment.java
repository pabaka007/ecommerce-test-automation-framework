package com.pabaka.framework.reporting;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.driver.GridUrl;
import com.pabaka.framework.utils.TestDataUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Builds the "Environment" widget of the Allure report: the file {@code environment.properties} in the
 * results directory, which Allure shows on the report's overview page.
 * <p>
 * It records what a reader needs to reproduce or judge a run: where it ran (URLs, local browsers or Selenium
 * Grid), how (browser, headless, retry budget) and with which random test data (the seed to pass as
 * {@code -Dtest.data.seed}). Values come from the same {@link ConfigReader} lookups the tests use, so the
 * report shows the effective settings, {@code -D} overrides included.
 */
public final class AllureEnvironment {

    /** Same key the Allure adapter reads (surefire sets it to {@code target/allure-results}). */
    public static final String RESULTS_DIR_KEY = "allure.results.directory";
    public static final String DEFAULT_RESULTS_DIR = "allure-results";
    public static final String FILE_NAME = "environment.properties";

    /** Keys are shown as-is in the report; kept to characters that need no escaping in a properties file. */
    private static final Pattern VALID_KEY = Pattern.compile("[A-Za-z0-9._-]+");

    private AllureEnvironment() {
    }

    /** Where the Allure adapter writes its results for this run (and therefore where Allure looks for the file). */
    public static Path resultsDirectory() {
        return Paths.get(System.getProperty(RESULTS_DIR_KEY, DEFAULT_RESULTS_DIR));
    }

    /** The effective settings of this run, in the order they are shown in the report. */
    public static Map<String, String> fromConfig() {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("Environment", System.getProperty("env", "qa"));
        env.put("Base.URL", ConfigReader.get("base.url"));
        env.put("API.Base.URL", ConfigReader.get("api.base.url"));
        env.put("Browser.Default", ConfigReader.get("browser"));
        env.put("Headless", ConfigReader.get("headless"));
        env.put("Execution", GridUrl.fromConfig().map(url -> "Selenium Grid " + url).orElse("Local browsers"));
        env.put("Retry.Max.Count", ConfigReader.get("retry.max.count"));
        env.put("Test.Data.Seed", String.valueOf(TestDataUtils.baseSeed()));
        env.put("Java", System.getProperty("java.version"));
        env.put("OS", System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        return env;
    }

    /**
     * Writes {@code entries} to {@code environment.properties} in {@code resultsDir}, creating the directory
     * if needed and replacing an older file, keeping the order of the map.
     *
     * @return the written file
     * @throws IllegalArgumentException if a key contains characters other than letters, digits, '.', '_', '-'
     */
    public static Path write(Path resultsDir, Map<String, String> entries) throws IOException {
        List<String> lines = new ArrayList<>(entries.size());
        entries.forEach((key, value) -> lines.add(validKey(key) + "=" + escapeValue(value)));
        Files.createDirectories(resultsDir);
        return Files.write(resultsDir.resolve(FILE_NAME), lines, StandardCharsets.UTF_8);
    }

    private static String validKey(String key) {
        if (key == null || !VALID_KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Allure environment key must match " + VALID_KEY + " but was '"
                    + key + "'");
        }
        return key;
    }

    /**
     * Allure reads the file with {@link java.util.Properties#load}: a backslash starts an escape sequence and a
     * line break would end the value, so backslashes are doubled and line breaks flattened to spaces.
     * {@code '='} and {@code ':'} after the first separator are plain text there and are kept for readability.
     */
    private static String escapeValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replaceAll("\\R", " ").strip();
    }
}
