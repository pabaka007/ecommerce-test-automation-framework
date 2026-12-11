package com.pabaka.framework.utils;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Reads test data from JSON files on the classpath (normally {@code src/test/resources/testdata/})
 * straight into the framework's model records, e.g.
 * {@code JsonDataReader.readList("testdata/golden-products.json", ProductDetails.class)}.
 * <p>
 * Keeping data in JSON separates <i>what</i> is tested from <i>how</i>: adding a scenario means
 * adding a JSON entry, not changing Java code, and the same files can later feed API tests.
 * <p>
 * Parsing is deliberately strict, so a typo in a data file fails loudly at load time with the
 * file name in the message, instead of silently producing a test that checks nothing:
 * <ul>
 *   <li>unknown fields fail (a misspelt {@code "prise"} is not quietly ignored),</li>
 *   <li>missing or {@code null} constructor fields fail (no half-filled records),</li>
 *   <li>trailing content after the JSON value fails.</li>
 * </ul>
 */
public final class JsonDataReader {

    /**
     * Thread-safe once configured, so one shared instance serves parallel data providers.
     */
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private JsonDataReader() {
    }

    /**
     * Reads a JSON array into an immutable list.
     *
     * @param resourcePath classpath location, e.g. {@code "testdata/search-terms.json"}
     * @param elementType  the type of each array element, e.g. a model record or {@code String.class}
     * @throws IllegalStateException if the file is missing, malformed, or contains {@code null} entries
     */
    public static <T> List<T> readList(String resourcePath, Class<T> elementType) {
        JavaType listType = MAPPER.getTypeFactory().constructCollectionType(List.class, elementType);
        List<T> items = read(resourcePath, listType);
        if (items.contains(null)) {
            throw new IllegalStateException("Test data file '" + resourcePath + "' contains a null entry");
        }
        return List.copyOf(items);
    }

    /**
     * Reads a single JSON value (usually an object) into the given type.
     *
     * @throws IllegalStateException if the file is missing or malformed
     */
    public static <T> T read(String resourcePath, Class<T> type) {
        return read(resourcePath, MAPPER.constructType(type));
    }

    private static <T> T read(String resourcePath, JavaType type) {
        try (InputStream in = open(resourcePath)) {
            T value = MAPPER.readValue(in, type);
            if (value == null) {
                throw new IllegalStateException("Test data file '" + resourcePath + "' contains only null");
            }
            return value;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read test data file '" + resourcePath
                    + "' as " + type.toCanonical() + ": " + e.getMessage(), e);
        }
    }

    private static InputStream open(String resourcePath) {
        InputStream in = JsonDataReader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IllegalStateException("Test data file not found on classpath: " + resourcePath);
        }
        return in;
    }
}
