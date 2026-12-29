package com.pabaka.framework.utils;

import com.pabaka.framework.driver.DriverManager;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;

/**
 * Answers "what is the user actually looking at?" questions that WebDriver itself does not.
 * <p>
 * {@link WebElement#isDisplayed()} only says an element <i>could</i> be seen (it is rendered and not
 * hidden by CSS); it stays {@code true} for an element scrolled far off-screen. Scroll behaviour can
 * only be verified by asking the browser where the element is relative to the visible window, which is
 * what {@link #isInViewport(WebElement)} does via {@code getBoundingClientRect()}.
 * <p>
 * Read-only by design: these methods never scroll, so calling them cannot change what they measure.
 * Like {@link WaitUtils}, they use the current thread's driver and are safe in parallel runs.
 */
public final class ViewportUtils {

    /**
     * True when at least part of the element's box overlaps the visible window. A zero-sized box
     * (e.g. {@code display:none}) never counts as in the viewport.
     */
    private static final String IN_VIEWPORT_SCRIPT =
            "const r = arguments[0].getBoundingClientRect();"
                    + "const h = window.innerHeight || document.documentElement.clientHeight;"
                    + "const w = window.innerWidth || document.documentElement.clientWidth;"
                    + "return r.width > 0 && r.height > 0"
                    + " && r.top < h && r.bottom > 0 && r.left < w && r.right > 0;";

    private ViewportUtils() {
    }

    private static JavascriptExecutor js() {
        return (JavascriptExecutor) DriverManager.getDriver();
    }

    public static boolean isInViewport(WebElement element) {
        return Boolean.TRUE.equals(js().executeScript(IN_VIEWPORT_SCRIPT, element));
    }

    /**
     * Vertical scroll position of the page in CSS pixels, rounded ({@code 0} = at the very top).
     */
    public static long getScrollY() {
        Object offset = js().executeScript("return Math.round(window.pageYOffset);");
        return ((Number) offset).longValue();
    }

    public static boolean isAtTop() {
        return getScrollY() == 0;
    }
}
