package com.pabaka.framework.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Properties;

/**
 * Loads environment configuration from src/test/resources/config/{env}.properties.
 * <p>
 * Lookup order for every key: JVM system property (-Dkey=value) first, then the properties file.
 * Select the environment with -Denv=qa (default: qa).
 */
public final class ConfigReader {

    private static final String DEFAULT_ENV = "qa";
    private static final Properties PROPERTIES = load();

    private ConfigReader() {
    }

    private static Properties load() {
        String env = System.getProperty("env", DEFAULT_ENV);
        String path = "config/" + env + ".properties";
        Properties props = new Properties();
        try (InputStream in = ConfigReader.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Config file not found on classpath: " + path);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config file: " + path, e);
        }
        return props;
    }

    public static String get(String key) {
        String value = System.getProperty(key, PROPERTIES.getProperty(key));
        if (value == null) {
            throw new IllegalArgumentException("Missing config key: " + key);
        }
        return value.trim();
    }

    /**
     * For keys that are legitimately absent in some runs, such as secrets that are only
     * passed in CI (-Dtest.user.password=...). Blank values are treated as absent.
     */
    public static Optional<String> getOptional(String key) {
        String value = System.getProperty(key, PROPERTIES.getProperty(key));
        return Optional.ofNullable(value).map(String::trim).filter(v -> !v.isEmpty());
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }
}
