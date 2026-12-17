package com.pabaka.framework.retry;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Opts a test method, or every test in a class, out of automatic retries.
 * <p>
 * Use it for tests that are deterministic by nature (browser-free unit tests, where a failure
 * is always a real bug) or that must not run twice. {@link RetryTransformer} skips anything
 * carrying this annotation.
 */
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface NoRetry {

    /** Why this test must not be retried; shown in the debug log. */
    String value() default "";
}
