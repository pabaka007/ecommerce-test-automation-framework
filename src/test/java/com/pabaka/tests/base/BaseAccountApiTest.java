package com.pabaka.tests.base;

import com.pabaka.framework.models.UserAccount;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.annotations.AfterMethod;

/**
 * Base class for API tests that create accounts: every test gets the same "create a fresh user,
 * always delete it afterwards" isolation, implemented once in {@link ApiAccountFixture}.
 */
public abstract class BaseAccountApiTest {

    protected final Logger log = LogManager.getLogger(getClass());

    private final ApiAccountFixture accounts = new ApiAccountFixture();

    /**
     * Precondition step: a fresh user that exists on the server and is queued for clean-up.
     */
    protected UserAccount givenRegisteredUser() {
        return accounts.registerNewUser();
    }

    /**
     * Queues {@code user} for deletion after the test. Call it as soon as the account exists, and
     * again with the new credentials if a test changes them, so clean-up always logs in correctly.
     */
    protected void trackForCleanup(UserAccount user) {
        accounts.track(user);
    }

    /**
     * For tests that delete the account themselves: nothing is left for clean-up to do.
     */
    protected void untrack() {
        accounts.untrack();
    }

    @AfterMethod(alwaysRun = true)
    public void deleteCreatedUser() {
        accounts.cleanUp();
    }
}
