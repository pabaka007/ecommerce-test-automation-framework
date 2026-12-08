package com.pabaka.tests.ui;

import com.pabaka.framework.models.ProductDetails;
import com.pabaka.framework.models.ProductSummary;
import com.pabaka.framework.pages.HomePage;
import com.pabaka.framework.pages.ProductDetailsPage;
import com.pabaka.framework.pages.ProductsPage;
import com.pabaka.framework.utils.TestDataUtils;
import com.pabaka.tests.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;

/**
 * UI tests for the product details page, reached the way a user does:
 * Home -> Products -> "View Product".
 * <p>
 * Two kinds of checks are combined on purpose:
 * <ul>
 *   <li><b>Consistency</b>: the details page must agree with the listing card that was clicked
 *       (same name, same price). This needs no hard-coded data and catches wiring bugs.</li>
 *   <li><b>Golden records</b>: a few well-known products are checked field by field, which
 *       catches wrong data (e.g. a product shown under the wrong brand or category).</li>
 * </ul>
 */
public class ProductDetailsTest extends BaseTest {

    private ProductsPage openProductsPage() {
        return new HomePage().goToProducts();
    }

    @Test(groups = {"smoke"},
            description = "Details page shows every field, and its name and price match the listing card")
    public void productDetailsShouldMatchListingCardAndShowAllFields() {
        ProductsPage productsPage = openProductsPage();
        List<ProductSummary> listed = productsPage.getProducts();
        Assert.assertFalse(listed.isEmpty(), "Catalogue should not be empty");
        ProductSummary firstCard = listed.get(0);

        ProductDetailsPage detailsPage = productsPage.viewProduct(firstCard.name());
        Assert.assertTrue(detailsPage.isLoaded(), "Product details page should be loaded");

        ProductDetails details = detailsPage.getProductDetails();
        Assert.assertEquals(details.toSummary(), firstCard,
                "Details page should show the same name and price as the card that was clicked");

        SoftAssert soft = new SoftAssert();
        soft.assertTrue(details.category().matches(".+ > .+"),
                "Category should look like '<Usertype> > <Category>': " + details);
        soft.assertTrue(details.price().matches("Rs\\. [\\d,]+"), "Price should look like 'Rs. <amount>': " + details);
        soft.assertFalse(details.availability().isBlank(), "Availability should not be blank: " + details);
        soft.assertFalse(details.condition().isBlank(), "Condition should not be blank: " + details);
        soft.assertFalse(details.brand().isBlank(), "Brand should not be blank: " + details);
        soft.assertTrue(detailsPage.isWriteReviewSectionDisplayed(), "'Write Your Review' section should be visible");
        soft.assertAll();
    }

    @DataProvider(name = "goldenProducts")
    public Object[][] goldenProducts() {
        return new Object[][]{
                {new ProductDetails("Blue Top", "Women > Tops", "Rs. 500", "In Stock", "New", "Polo")},
                {new ProductDetails("Men Tshirt", "Men > Tshirts", "Rs. 400", "In Stock", "New", "H&M")},
                {new ProductDetails("Sleeveless Dress", "Women > Dress", "Rs. 1000", "In Stock", "New", "Madame")},
        };
    }

    @Test(dataProvider = "goldenProducts", groups = {"regression"},
            description = "Known products show the expected category, price, stock, condition and brand")
    public void productDetailsShouldMatchExpectedData(ProductDetails expected) {
        ProductDetails actual = openProductsPage()
                .viewProduct(expected.name())
                .getProductDetails();

        // Records compare field by field, and the failure message prints both records in full.
        Assert.assertEquals(actual, expected, "Product details for '" + expected.name() + "'");
    }

    @Test(groups = {"regression"}, description = "Quantity defaults to 1 and accepts a new value")
    public void quantityShouldDefaultToOneAndAcceptNewValue() {
        ProductDetailsPage detailsPage = openProductsPage().viewProduct("Blue Top");

        Assert.assertEquals(detailsPage.getQuantity(), "1", "Quantity should default to 1");
        Assert.assertEquals(detailsPage.setQuantity(4).getQuantity(), "4", "Quantity should be updatable");
    }

    @Test(groups = {"regression"}, description = "Submitting a product review shows a thank-you message")
    public void submittingReviewShouldShowThankYouMessage() {
        ProductDetailsPage detailsPage = openProductsPage().viewProduct("Blue Top");

        detailsPage.submitReview(
                "Pabaka QA",
                TestDataUtils.uniqueEmail("qa.review"),
                "Automated review: fabric quality and fit are as described.");

        Assert.assertEquals(detailsPage.getReviewSuccessMessage(), ProductDetailsPage.REVIEW_THANK_YOU_MESSAGE);
    }
}
