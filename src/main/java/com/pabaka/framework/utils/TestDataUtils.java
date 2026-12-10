package com.pabaka.framework.utils;

import com.pabaka.framework.models.PaymentCard;
import com.pabaka.framework.models.UserAccount;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Builds test data that is unique per call, so tests never depend on (or collide with)
 * data left behind by other runs or by tests running in parallel.
 * <p>
 * Values other than the email are fixed and realistic on purpose; randomised data
 * (Java Faker) is planned for a later iteration.
 */
public final class TestDataUtils {

    private static final String EMAIL_DOMAIN = "example.com";

    private TestDataUtils() {
    }

    /**
     * e.g. {@code qa.signup.3f2a9c1b7d@example.com}. The example.com domain is reserved
     * (RFC 2606), so no real mailbox can ever receive mail from a test run.
     */
    public static String uniqueEmail(String prefix) {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return prefix + "." + token + "@" + EMAIL_DOMAIN;
    }

    public static UserAccount newUser() {
        return new UserAccount(
                "Pabaka QA",
                uniqueEmail("qa.signup"),
                "Str0ng!Pass_" + UUID.randomUUID().toString().substring(0, 6),
                UserAccount.Title.MR,
                LocalDate.of(1999, 8, 21),
                "Pabaka",
                "Tester",
                new UserAccount.Address(
                        "QA Labs",
                        "221B Test Street",
                        "Floor 2",
                        "India",
                        "Odisha",
                        "Bhubaneswar",
                        "751001"),
                "9876543210",
                true,
                false);
    }

    /**
     * A card for the demo payment form. 4111 1111 1111 1111 is the industry-standard Visa
     * test number (it passes the Luhn check but can never be charged), and the expiry is
     * always in the future, so the data does not "expire" and break the suite one day.
     */
    public static PaymentCard testCard(UserAccount cardHolder) {
        LocalDate expiry = LocalDate.now().plusYears(3);
        return new PaymentCard(
                cardHolder.firstName() + " " + cardHolder.lastName(),
                "4111111111111111",
                "123",
                String.format("%02d", expiry.getMonthValue()),
                String.valueOf(expiry.getYear()));
    }
}
