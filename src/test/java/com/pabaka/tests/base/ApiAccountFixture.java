package com.pabaka.tests.base;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.utils.TestDataUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The "create a fresh user through the API, always delete it afterwards" lifecycle, as a reusable
 * component. It is shared by composition, not inheritance: API tests ({@link BaseAccountApiTest})
 * and hybrid tests ({@link BaseHybridTest}) already extend different base classes, and Java has no
 * multiple inheritance, so each base class owns one fixture and delegates to it.
 * <p>
 * The tracked user is held in a {@link ThreadLocal}: TestNG shares one instance of a test class
 * between all its methods, and with {@code parallel="methods"} a plain field would be overwritten
 * by another thread, deleting the wrong account.
 */
public final class ApiAccountFixture {

    private static final Logger LOG = LogManager.getLogger(ApiAccountFixture.class);

    private final ThreadLocal<UserAccount> trackedUser = new ThreadLocal<>();

    /**
     * Creates a brand-new user (unique email) through {@code POST /createAccount}, fails fast if
     * the API does not confirm it, and queues it for clean-up.
     */
    public UserAccount registerNewUser() {
        UserAccount user = TestDataUtils.newUser();
        AccountApiClient.registerUser(user);
        track(user);
        LOG.info("Created test account {} via API", user.email());
        return user;
    }

    /**
     * Queues {@code user} for deletion. Call it again with the new credentials if a test changes
     * them, so clean-up always authenticates correctly.
     */
    public void track(UserAccount user) {
        trackedUser.set(user);
    }

    /**
     * For tests that delete the account themselves: nothing is left for clean-up to do.
     */
    public void untrack() {
        trackedUser.remove();
    }

    /**
     * Deletes the tracked user, if any, and clears the slot for the next test on this thread.
     * A failed clean-up is logged, not thrown, so it can never hide the real test result.
     */
    public void cleanUp() {
        UserAccount user = trackedUser.get();
        trackedUser.remove();
        if (user == null) {
            return;
        }
        try {
            AccountApiClient.deleteAccount(user.email(), user.password())
                    .then()
                    .spec(ApiSpecs.respondedWith(200, AccountApiClient.ACCOUNT_DELETED));
            LOG.info("Deleted test account {} via API", user.email());
        } catch (AssertionError | RuntimeException e) {
            LOG.warn("Could not delete test account {}: {}", user.email(), e.getMessage());
        }
    }
}
