package com.pabaka.framework.utils;

import com.pabaka.framework.config.ConfigReader;
import com.pabaka.framework.models.PaymentCard;
import com.pabaka.framework.models.UserAccount;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Builds test data that is unique per call, so tests never depend on (or collide with)
 * data left behind by other runs or by tests running in parallel.
 * <p>
 * Profiles are randomised by {@link TestDataFaker}. The run uses one base seed, taken from
 * {@code test.data.seed} when set, otherwise picked at random, and logged at start-up, so the data of
 * a failed run can be replayed with {@code -Dtest.data.seed=<seed>}. Each test thread gets its own
 * faker (base seed + thread number), which keeps generation thread-safe under parallel runs.
 * <p>
 * Emails and passwords are deliberately <b>not</b> seeded: replaying a seed must not recreate an
 * email that an earlier run already registered, or the replay would fail with "email already exists".
 */
public final class TestDataUtils {

    public static final String SEED_KEY = "test.data.seed";

    private static final Logger LOG = LogManager.getLogger(TestDataUtils.class);
    private static final String EMAIL_DOMAIN = "example.com";

    private static final long BASE_SEED = resolveBaseSeed();
    private static final AtomicLong NEXT_THREAD_NUMBER = new AtomicLong();
    private static final ThreadLocal<TestDataFaker> FAKER = ThreadLocal.withInitial(
            () -> new TestDataFaker(BASE_SEED + NEXT_THREAD_NUMBER.getAndIncrement()));

    private TestDataUtils() {
    }

    /** The base seed of this run (what to pass as {@code -Dtest.data.seed} to replay its data). */
    public static long baseSeed() {
        return BASE_SEED;
    }

    /**
     * Parses a configured seed, failing fast with the config key in the message if it is not a number.
     */
    public static long parseSeed(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(SEED_KEY + " must be a whole number but was '" + value + "'", e);
        }
    }

    private static long resolveBaseSeed() {
        long seed = ConfigReader.getOptional(SEED_KEY)
                .map(TestDataUtils::parseSeed)
                .orElseGet(() -> new SecureRandom().nextLong());
        LOG.info("Random test data seed: {} (replay this run's data with -D{}={})", seed, SEED_KEY, seed);
        return seed;
    }

    /**
     * e.g. {@code qa.signup.3f2a9c1b7d@example.com}. The example.com domain is reserved
     * (RFC 2606), so no real mailbox can ever receive mail from a test run.
     */
    public static String uniqueEmail(String prefix) {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return prefix + "." + token + "@" + EMAIL_DOMAIN;
    }

    /** A new user with a unique email and password and a random, realistic profile. */
    public static UserAccount newUser() {
        return FAKER.get().user(
                uniqueEmail("qa.signup"),
                "Str0ng!Pass_" + UUID.randomUUID().toString().substring(0, 6));
    }

    /**
     * The same account (same email and password, so the server can identify it) with every
     * editable profile field changed: title, name, date of birth, names, address and phone.
     * Changing <i>all</i> of them means an update test catches a field the server silently ignores.
     */
    public static UserAccount updatedProfileOf(UserAccount user) {
        return FAKER.get().updatedProfileOf(user);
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
