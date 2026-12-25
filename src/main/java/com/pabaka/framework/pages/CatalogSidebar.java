package com.pabaka.framework.pages;

import com.pabaka.framework.models.BrandEntry;
import com.pabaka.framework.models.CategoryFilter;
import com.pabaka.framework.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * The left sidebar shown on the home page and on every product listing: a "Category" accordion
 * (Women / Men / Kids, each expanding to its sub-categories) and a "Brands" list with a product
 * count per brand.
 * <p>
 * It is a page <i>component</i> rather than a page: it has no URL of its own and is reached
 * through {@link HomePage#sidebar()} or {@link ProductListingPage#sidebar()}, so the same
 * locators and waits are not repeated in every page that includes it.
 * <p>
 * The site's theme renders sidebar labels in upper case, so names are matched case-insensitively
 * and tests should compare them the same way.
 */
public class CatalogSidebar extends BasePage {

    private final By categoryAccordion = By.id("accordian"); // sic: the site's own id
    private final By categoryToggles = By.cssSelector("#accordian h4.panel-title a");
    private final By brandList = By.cssSelector("div.brands-name");
    private final By brandLinks = By.cssSelector("div.brands-name a[href*='/brand_products/']");
    private final By brandCount = By.tagName("span");
    private final By listingHeading = By.cssSelector("div.features_items h2.title");

    public boolean isCategorySectionDisplayed() {
        return isDisplayed(categoryAccordion);
    }

    public boolean isBrandSectionDisplayed() {
        return isDisplayed(brandList);
    }

    /**
     * Top-level categories in display order, e.g. {@code [WOMEN, MEN, KIDS]}.
     */
    public List<String> getCategoryNames() {
        return WaitUtils.waitForAllVisible(categoryToggles).stream()
                .map(toggle -> toggle.getText().trim())
                .toList();
    }

    /**
     * Expands {@code category} (if it is not open yet) and returns its sub-categories in display order.
     */
    public List<String> getSubCategoryNames(String category) {
        return WaitUtils.waitForAllVisible(subCategoryLinks(expand(category))).stream()
                .map(link -> link.getText().trim())
                .toList();
    }

    /**
     * Opens a category listing, e.g. Women &gt; Dress, and waits for it to replace the current page.
     *
     * @throws NoSuchElementException if the category or sub-category is not in the sidebar
     */
    public FilteredProductsPage openCategory(CategoryFilter filter) {
        String panelSelector = expand(filter.category());
        WebElement link = findByText(subCategoryLinks(panelSelector), filter.subCategory(),
                "sub-category of " + filter.category(), element -> element.getText().trim());
        String href = link.getDomAttribute("href");
        return navigateTo(By.cssSelector("#accordian a[href='" + href + "']"), FilteredProductsPage.CATEGORY_PATH);
    }

    /**
     * Every brand with the product count the sidebar shows next to it, in display order.
     */
    public List<BrandEntry> getBrands() {
        return WaitUtils.waitForAllVisible(brandLinks).stream()
                .map(this::toBrandEntry)
                .toList();
    }

    /**
     * Opens the listing of {@code brandName} and waits for it to replace the current page.
     *
     * @throws NoSuchElementException if the brand is not in the sidebar
     */
    public FilteredProductsPage openBrand(String brandName) {
        WebElement link = findByText(brandLinks, brandName, "brand", element -> toBrandEntry(element).name());
        String href = link.getDomAttribute("href");
        return navigateTo(By.cssSelector("div.brands-name a[href='" + href + "']"), FilteredProductsPage.BRAND_PATH);
    }

    /**
     * Opens a category panel and returns its CSS selector (e.g. {@code "#Women"}).
     * <p>
     * The panel id is read from the toggle's {@code href} instead of being derived from the
     * label, so the locator follows the markup. Clicking an already open panel would close it,
     * hence the state check. Bootstrap animates the panel: it carries {@code collapsing} during
     * the transition and {@code collapse in} once fully open, so waiting for {@code .in} is the
     * explicit "animation finished" signal before anything inside is clicked.
     */
    private String expand(String category) {
        WebElement toggle = findByText(categoryToggles, category, "category", element -> element.getText().trim());
        String panelSelector = toggle.getDomAttribute("href");
        if (!hasClass(WaitUtils.waitForPresence(By.cssSelector(panelSelector)), "in")) {
            click(By.cssSelector("#accordian h4.panel-title a[href='" + panelSelector + "']"));
        }
        waitForVisible(By.cssSelector(panelSelector + ".in"));
        return panelSelector;
    }

    private static By subCategoryLinks(String panelSelector) {
        return By.cssSelector(panelSelector + " .panel-body a");
    }

    /**
     * Clicks a sidebar link and waits for the new listing. Category and brand listings share URL
     * prefixes and the heading locator with each other, so the reliable signal that the new page
     * has replaced the old one is the old heading going stale (same approach as
     * {@link ProductsPage#searchFor(String)}).
     */
    private FilteredProductsPage navigateTo(By link, String pathFragment) {
        WebElement headingBefore = waitForVisible(listingHeading);
        click(link);
        WaitUtils.waitForStaleness(headingBefore);
        return new FilteredProductsPage().waitUntilLoaded(pathFragment);
    }

    /**
     * The brand link holds the count in a nested span and the name as its own text, e.g.
     * {@code <a><span>(6)</span>Polo</a>}, so the name is the link text minus the count.
     */
    private BrandEntry toBrandEntry(WebElement link) {
        String countText = link.findElement(brandCount).getText().trim();
        String name = link.getText().replace(countText, "").trim();
        String digits = countText.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            throw new IllegalStateException("Brand '" + name + "' has no product count, found '" + countText + "'");
        }
        return new BrandEntry(name, Integer.parseInt(digits));
    }

    private static WebElement findByText(By locator, String expected, String what,
                                         Function<WebElement, String> label) {
        List<WebElement> elements = WaitUtils.waitForAllVisible(locator);
        return elements.stream()
                .filter(element -> label.apply(element).equalsIgnoreCase(expected))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("No " + what + " '" + expected
                        + "' in the sidebar. Listed: " + elements.stream().map(label).toList()));
    }

    private static boolean hasClass(WebElement element, String cssClass) {
        String classes = element.getDomAttribute("class");
        return classes != null && Arrays.asList(classes.trim().split("\\s+")).contains(cssClass);
    }
}
