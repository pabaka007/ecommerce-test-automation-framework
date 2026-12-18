package com.pabaka.framework.utils;

import com.pabaka.framework.models.UserAccount;
import net.datafaker.Faker;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Generates realistic, randomised user profiles with <a href="https://www.datafaker.net">Datafaker</a>.
 * <p>
 * Every instance is driven by an explicit seed: the same seed (and the same clock) always produces
 * the same sequence of users. Random data finds bugs that one hard-coded profile never would
 * (long names, multi-word cities, different countries), and the seed makes any failure it finds
 * reproducible: rerun with the seed from the log and you get exactly the same data.
 * <p>
 * Generated values are restricted to what the signup form on automationexercise.com accepts and
 * displays unchanged: plain ASCII letters, digits, spaces, dots and hyphens (no apostrophes such as
 * "O'Kon", which would turn a text comparison into an HTML-escaping test), a country from the
 * site's dropdown, a 10-digit mobile number and an adult date of birth.
 * <p>
 * Not thread-safe (the underlying {@link Random} is shared state); {@link TestDataUtils} gives each
 * test thread its own instance.
 */
public final class TestDataFaker {

    /** The options of the "Country" dropdown on the signup form. */
    public static final List<String> SUPPORTED_COUNTRIES = List.of(
            "India", "United States", "Canada", "Australia", "Israel", "New Zealand", "Singapore");

    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 65;

    /** Characters a generated text value may contain (see class comment). */
    private static final String UNSAFE_CHARACTERS = "[^A-Za-z0-9 .\\-]";
    private static final int MAX_ATTEMPTS = 50;

    private final long seed;
    private final Clock clock;
    private final Faker faker;

    public TestDataFaker(long seed) {
        this(seed, Clock.systemDefaultZone());
    }

    /**
     * @param seed  drives every generated value
     * @param clock "today" for date-of-birth calculations; tests pass a fixed clock so the same seed
     *              gives the same user on any day
     */
    public TestDataFaker(long seed, Clock clock) {
        this.seed = seed;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.faker = new Faker(Locale.US, new Random(seed));
    }

    public long seed() {
        return seed;
    }

    /**
     * A new random user. Email and password are passed in rather than generated, because they must be
     * unique on every run, even when the seed is fixed to replay a run's data (see {@link TestDataUtils}).
     */
    public UserAccount user(String email, String password) {
        String firstName = firstName();
        String lastName = lastName();
        return new UserAccount(
                firstName + " " + lastName,
                email,
                password,
                title(),
                dateOfBirth(),
                firstName,
                lastName,
                new UserAccount.Address(
                        company(),
                        streetAddress(),
                        secondaryAddress(),
                        country(),
                        state(),
                        city(),
                        zipcode()),
                mobileNumber(),
                faker.bool().bool(),
                faker.bool().bool());
    }

    /**
     * The same account (same email and password, so the server can still identify it) with every
     * editable profile field changed. Each new value is guaranteed to differ from the old one, so an
     * update test can never pass by accident because a random value happened to repeat, and a field
     * the server silently ignores is always caught.
     */
    public UserAccount updatedProfileOf(UserAccount user) {
        UserAccount.Address old = user.address();
        String firstName = differentFrom(user.firstName(), this::firstName);
        String lastName = differentFrom(user.lastName(), this::lastName);
        return new UserAccount(
                firstName + " " + lastName,
                user.email(),
                user.password(),
                user.title() == UserAccount.Title.MR ? UserAccount.Title.MRS : UserAccount.Title.MR,
                differentFrom(user.dateOfBirth(), this::dateOfBirth),
                firstName,
                lastName,
                new UserAccount.Address(
                        differentFrom(old.company(), this::company),
                        differentFrom(old.address1(), this::streetAddress),
                        differentFrom(old.address2(), this::secondaryAddress),
                        differentFrom(old.country(), this::country),
                        differentFrom(old.state(), this::state),
                        differentFrom(old.city(), this::city),
                        differentFrom(old.zipcode(), this::zipcode)),
                differentFrom(user.mobileNumber(), this::mobileNumber),
                !user.newsletter(),
                !user.specialOffers());
    }

    // ---------- single fields ----------

    private String firstName() {
        return safe(faker.name().firstName());
    }

    private String lastName() {
        return safe(faker.name().lastName());
    }

    private UserAccount.Title title() {
        return faker.bool().bool() ? UserAccount.Title.MR : UserAccount.Title.MRS;
    }

    /** A date of birth for someone aged between {@link #MIN_AGE} and {@link #MAX_AGE} today. */
    private LocalDate dateOfBirth() {
        LocalDate today = LocalDate.now(clock);
        LocalDate youngest = today.minusYears(MIN_AGE);
        LocalDate oldest = today.minusYears(MAX_AGE).plusDays(1);
        long span = ChronoUnit.DAYS.between(oldest, youngest);
        return oldest.plusDays(faker.number().numberBetween(0L, span + 1));
    }

    private String company() {
        return safe(faker.company().name());
    }

    private String streetAddress() {
        return safe(faker.address().streetAddress());
    }

    private String secondaryAddress() {
        return safe(faker.address().secondaryAddress());
    }

    private String country() {
        return SUPPORTED_COUNTRIES.get(faker.number().numberBetween(0, SUPPORTED_COUNTRIES.size()));
    }

    private String state() {
        return safe(faker.address().state());
    }

    private String city() {
        return safe(faker.address().city());
    }

    private String zipcode() {
        return safe(faker.address().zipCode());
    }

    /** 10 digits starting with 9, e.g. 9483017265. */
    private String mobileNumber() {
        return faker.numerify("9#########");
    }

    // ---------- helpers ----------

    /** Removes characters outside the safe set and normalises whitespace ("O'Kon  Ltd" -> "OKon Ltd"). */
    static String safe(String value) {
        return value.replaceAll(UNSAFE_CHARACTERS, "").replaceAll("\\s+", " ").trim();
    }

    private static <T> T differentFrom(T current, Supplier<T> generator) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            T candidate = generator.get();
            if (!candidate.equals(current)) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "Could not generate a value different from '" + current + "' in " + MAX_ATTEMPTS + " attempts");
    }
}
