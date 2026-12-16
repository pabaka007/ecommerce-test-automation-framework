package com.pabaka.tests.base;

import com.pabaka.framework.models.UserAccount;
import com.pabaka.framework.pages.HomePage;
import org.testng.annotations.AfterMethod;

/**
 * Base class for hybrid tests: test data is arranged through the API (fast, no UI flakiness) and
 * the behaviour under test is exercised and verified in the browser, or the other way round.
 * <p>
 * It extends {@link BaseTest} for the per-test browser and owns an {@link ApiAccountFixture} for
 * the API-created users, so a hybrid test gets both without duplicating either lifecycle.
 * The clean-up is a pure API call, so it works even when the browser session has already died.
 */
public abstract class BaseHybridTest extends BaseTest {

    private final ApiAccountFixture accounts = new ApiAccountFixture();

    /**
     * Precondition step: a fresh user created via {@code POST /createAccount} (well under a second,
     * versus several seconds of signup form filling) and queued for API clean-up.
     */
    protected UserAccount givenUserRegisteredViaApi() {
        return accounts.registerNewUser();
    }

    /**
     * Queues {@code user} for deletion after the test; call it again if the test changes the
     * credentials the clean-up must authenticate with.
     */
    protected void trackForCleanup(UserAccount user) {
        accounts.track(user);
    }

    /**
     * For tests whose subject is deleting the account: nothing is left for clean-up to do.
     */
    protected void untrack() {
        accounts.untrack();
    }

    /**
     * Logs {@code user} in through the login form and waits for the "Logged in as" header.
     */
    protected HomePage logInViaUi(UserAccount user) {
        return new HomePage().goToSignupLogin().loginAs(user.email(), user.password());
    }

    // Named differently from BaseTest#tearDown on purpose: same name would override it and the
    // browser would never be closed.
    @AfterMethod(alwaysRun = true)
    public void deleteApiCreatedUser() {
        accounts.cleanUp();
    }
}
