package com.pabaka.tests.unit;

import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.retry.NoRetry;
import com.pabaka.framework.utils.TestDataFaker;
import com.pabaka.framework.utils.TestDataUtils;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Browser-free checks for the randomised test data.
 * <p>
 * Every generator here is built from an explicit seed and a fixed clock, so these "random" tests
 * are fully deterministic: they check many different profiles, but always the same ones.
 */
@NoRetry("deterministic unit tests: a failure here is always a real bug")
public class TestDataFakerTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.now(FIXED_CLOCK);
    private static final String EMAIL = "qa.unit@example.com";
    private static final String PASSWORD = "Str0ng!Pass_unit";

    /** Safe text: starts and ends with a letter or digit, single spaces, only letters, digits, '.', '-'. */
    private static final String SAFE_TEXT = "[A-Za-z0-9.\\-]+( [A-Za-z0-9.\\-]+)*";

    @DataProvider(name = "seeds")
    public static Object[][] seeds() {
        return IntStream.rangeClosed(1, 30)
                .mapToObj(seed -> new Object[] {(long) seed})
                .toArray(Object[][]::new);
    }

    @Test(groups = {"unit"}, description = "The same seed always produces the same sequence of users")
    public void sameSeedReproducesTheSameUsers() {
        TestDataFaker first = new TestDataFaker(2026L, FIXED_CLOCK);
        TestDataFaker second = new TestDataFaker(2026L, FIXED_CLOCK);

        for (int i = 0; i < 5; i++) {
            Assert.assertEquals(second.user(EMAIL, PASSWORD), first.user(EMAIL, PASSWORD),
                    "User #" + (i + 1) + " should be identical for the same seed");
        }
    }

    @Test(groups = {"unit"}, description = "Different seeds produce different profiles")
    public void differentSeedsProduceDifferentUsers() {
        Set<UserAccount> users = new HashSet<>();
        for (Object[] row : seeds()) {
            users.add(new TestDataFaker((long) row[0], FIXED_CLOCK).user(EMAIL, PASSWORD));
        }
        Assert.assertEquals(users.size(), seeds().length, "Every seed should give a distinct profile");
    }

    @Test(groups = {"unit"}, dataProvider = "seeds",
            description = "Generated users only contain values the signup form accepts and displays unchanged")
    public void generatedUserIsValidForTheSignupForm(long seed) {
        UserAccount user = new TestDataFaker(seed, FIXED_CLOCK).user(EMAIL, PASSWORD);
        UserAccount.Address address = user.address();

        SoftAssert soft = new SoftAssert();
        soft.assertEquals(user.email(), EMAIL, "Email must be the one passed in");
        soft.assertEquals(user.password(), PASSWORD, "Password must be the one passed in");
        soft.assertEquals(user.name(), user.firstName() + " " + user.lastName(), "Display name");
        for (String value : List.of(user.firstName(), user.lastName(), address.company(), address.address1(),
                address.address2(), address.state(), address.city(), address.zipcode())) {
            soft.assertTrue(value.matches(SAFE_TEXT), "Unsafe or blank generated value '" + value + "' in " + user);
        }
        soft.assertTrue(TestDataFaker.SUPPORTED_COUNTRIES.contains(address.country()),
                "Country must be a signup dropdown option: " + address.country());
        soft.assertTrue(user.mobileNumber().matches("9\\d{9}"), "Mobile number: " + user.mobileNumber());

        LocalDate youngest = TODAY.minusYears(TestDataFaker.MIN_AGE);
        LocalDate oldest = TODAY.minusYears(TestDataFaker.MAX_AGE);
        soft.assertFalse(user.dateOfBirth().isAfter(youngest), "User must be an adult: " + user.dateOfBirth());
        soft.assertTrue(user.dateOfBirth().isAfter(oldest), "User is too old: " + user.dateOfBirth());
        soft.assertAll();
    }

    @Test(groups = {"unit"}, dataProvider = "seeds",
            description = "An updated profile keeps the identity but changes every editable field")
    public void updatedProfileChangesEveryEditableField(long seed) {
        TestDataFaker faker = new TestDataFaker(seed, FIXED_CLOCK);
        UserAccount original = faker.user(EMAIL, PASSWORD);
        UserAccount updated = faker.updatedProfileOf(original);
        UserAccount.Address before = original.address();
        UserAccount.Address after = updated.address();

        SoftAssert soft = new SoftAssert();
        soft.assertEquals(updated.email(), original.email(), "Email identifies the account and must not change");
        soft.assertEquals(updated.password(), original.password(), "Password must not change");
        soft.assertNotEquals(updated.name(), original.name(), "name");
        soft.assertNotEquals(updated.title(), original.title(), "title");
        soft.assertNotEquals(updated.dateOfBirth(), original.dateOfBirth(), "dateOfBirth");
        soft.assertNotEquals(updated.firstName(), original.firstName(), "firstName");
        soft.assertNotEquals(updated.lastName(), original.lastName(), "lastName");
        soft.assertNotEquals(after.company(), before.company(), "company");
        soft.assertNotEquals(after.address1(), before.address1(), "address1");
        soft.assertNotEquals(after.address2(), before.address2(), "address2");
        soft.assertNotEquals(after.country(), before.country(), "country");
        soft.assertNotEquals(after.state(), before.state(), "state");
        soft.assertNotEquals(after.city(), before.city(), "city");
        soft.assertNotEquals(after.zipcode(), before.zipcode(), "zipcode");
        soft.assertNotEquals(updated.mobileNumber(), original.mobileNumber(), "mobileNumber");
        soft.assertNotEquals(updated.newsletter(), original.newsletter(), "newsletter");
        soft.assertNotEquals(updated.specialOffers(), original.specialOffers(), "specialOffers");
        soft.assertAll();
    }

    @Test(groups = {"unit"}, description = "Emails stay unique across users, whatever the seed")
    public void newUsersHaveUniqueEmails() {
        Set<String> emails = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            UserAccount user = TestDataUtils.newUser();
            Assert.assertTrue(user.email().endsWith("@example.com"), "Reserved test domain expected: " + user.email());
            Assert.assertTrue(emails.add(user.email()), "Duplicate email: " + user.email());
        }
    }

    @Test(groups = {"unit"}, description = "A non-numeric seed is rejected with the config key in the message",
            expectedExceptions = IllegalArgumentException.class,
            expectedExceptionsMessageRegExp = ".*test\\.data\\.seed.*")
    public void invalidSeedIsRejected() {
        TestDataUtils.parseSeed("not-a-number");
    }
}
