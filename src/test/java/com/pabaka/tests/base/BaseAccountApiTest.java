package com.pabaka.tests.base;

import com.pabaka.framework.api.AccountApiClient;
import com.pabaka.framework.api.ApiSpecs;
import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.utils.TestDataUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.annotations.AfterMethod;

/**
 * Base class for API tests that create accounts: it owns the "create a fresh user, always delete
 * it afterwards" lifecycle so every account test class gets the same isolation and clean-up.
 * <p>
 * The user is held in a {@link ThreadLocal}: TestNG shares one instance of a test class between
 * all its methods, and with {@code parallel="methods"} a plain field would be overwritten by
 * another thread, deleting the wrong account.
 */
public abstract class BaseAccountApiTest {

    protected final Logger log = LogManager.getLogger(getClass());

    private final ThreadLocal<UserAccount> createdUser = new ThreadLocal<>();

    /**
     * Precondition step: a fresh user that exists on the server and is queued for clean-up.
     */
    protected UserAccount givenRegisteredUser() {
        UserAccount user = TestDataUtils.newUser();
        AccountApiClient.registerUser(user);
        trackForCleanup(user);
        log.info("Created test account {} via API", user.email());
        return user;
    }

    /**
     * Queues {@code user} for deletion after the test. Call it as soon as the account exists, and
     * again with the new credentials if a test changes them, so clean-up always logs in correctly.
     */
    protected void trackForCleanup(UserAccount user) {
        createdUser.set(user);
    }

    /**
     * For tests that delete the account themselves: nothing is left for clean-up to do.
     */
    protected void untrack() {
        createdUser.remove();
    }

    /**
     * Deletes the user created by the test, if any. A failed clean-up is logged, not thrown, so it
     * can never hide the real test result.
     */
    @AfterMethod(alwaysRun = true)
    public void deleteCreatedUser() {
        UserAccount user = createdUser.get();
        createdUser.remove();
        if (user == null) {
            return;
        }
        try {
            AccountApiClient.deleteAccount(user.email(), user.password())
                    .then()
                    .spec(ApiSpecs.respondedWith(200, AccountApiClient.ACCOUNT_DELETED));
            log.info("Deleted test account {} via API", user.email());
        } catch (AssertionError | RuntimeException e) {
            log.warn("Could not delete test account {}: {}", user.email(), e.getMessage());
        }
    }
}
