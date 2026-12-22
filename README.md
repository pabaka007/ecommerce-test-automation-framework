# E-Commerce Test Automation Framework

[![Tests](https://github.com/pabaka007/ecommerce-test-automation-framework/actions/workflows/tests.yml/badge.svg)](https://github.com/pabaka007/ecommerce-test-automation-framework/actions/workflows/tests.yml)

A hybrid **UI + API** test automation framework for an e-commerce application
([automationexercise.com](https://automationexercise.com)), built with **Java 17, Selenium 4, TestNG and REST Assured**.

> 🚧 Under active development. See the [roadmap](#roadmap) for progress.

## Tech stack

| Area | Tool |
|---|---|
| Language / build | Java 17, Maven |
| UI automation | Selenium 4 (Selenium Manager for drivers) |
| Test runner | TestNG |
| API automation | REST Assured 5 (shared request/response specs, Jackson-mapped records) |
| Test data | JSON + Jackson (strict parsing into Java records), Datafaker (seeded random profiles) |
| Logging | Log4j2 |
| Reporting | Allure 2 (TestNG adapter, failure screenshots + page source, REST Assured request/response attachments, environment widget) |
| Parallel / cross-browser | TestNG `parallel="methods"` + cross-browser suite (Chrome, Firefox, Edge) |
| Remote execution | Selenium Grid 4 on Docker (docker-compose hub + Chrome/Firefox/Edge nodes), `RemoteWebDriver` |
| CI | GitHub Actions (smoke on push/PR, nightly regression, manual runs; Allure report + failure evidence as artifacts) |

## Project structure

```
src
├── main/java/com/pabaka/framework
│   ├── api/       ApiSpecs (shared request/response specs), ApiEndpoints, CatalogApiClient (list + search),
│   │              AccountApiClient (create / verify login / update / get details / delete),
│   │              models/ – API response records (ApiProduct, ApiBrand, ApiUser, ...)
│   ├── config/    ConfigReader – env-based config with -D overrides
│   ├── driver/    DriverFactory (local or Selenium Grid, shared browser options), DriverManager (ThreadLocal),
│   │              BrowserType, GridUrl (validated grid.url: blank = local)
│   ├── listeners/ TestListener – lifecycle logging + failure evidence (screenshot, page source) for TestNG and Allure;
│   │              ParallelSuiteConfigurer – -Dparallel.mode / -Dthread.count override the suite XML;
│   │              AllureEnvironmentListener – writes the run's effective settings into the Allure results
│   ├── models/    Test-data models (UserAccount, ProductSummary, ProductDetails, CartItem, AddressDetails, PaymentCard records)
│   ├── pages/     Page Objects (BasePage with explicit-wait helpers)
│   ├── reporting/ AllureAttachments (failure screenshot, page URL + HTML), AllureEnvironment (report environment widget)
│   ├── retry/     RetryAnalyzer (config-driven retry budget), RetryTransformer (applies it to every test), @NoRetry opt-out
│   └── utils/     WaitUtils (explicit waits), ScreenshotUtil, TestDataUtils (unique test data), PriceUtils,
│                  TestDataFaker (seeded, form-safe random user profiles),
│                  JsonDataReader (JSON test data -> records)
└── test
    ├── java/com/pabaka/tests
    │   ├── api/   API test classes (no browser)
    │   ├── base/  BaseTest – browser setup / teardown; ApiAccountFixture – create + always-delete API users,
    │   │          shared by BaseAccountApiTest (API) and BaseHybridTest (browser + API)
    │   ├── data/  TestDataProviders – shared, JSON-backed TestNG data providers
    │   ├── hybrid/ Hybrid tests – arrange via API, act/verify in the UI (and the reverse)
    │   ├── ui/    UI test classes
    │   └── unit/  Browser-free framework tests (test data validation, random data generator, retry policy + wiring,
    │              per-thread driver isolation, parallel settings overrides,
    │              grid URL validation + browser options, Allure environment file);
    │              unit/fixtures/ – deliberately failing tests run only inside a nested TestNG run
    └── resources
        ├── config/qa.properties
        ├── testdata/        JSON test data (search terms, golden products)
        ├── fixtures/json/   deliberately broken JSON for reader tests
        ├── testng.xml   full regression suite
        ├── smoke.xml    smoke suite
        ├── api.xml      API-only suite
        ├── cross-browser.xml  smoke tests on Chrome, Firefox and Edge side by side
        └── log4j2.xml
.github/workflows/tests.yml   CI: headless smoke on push/PR, nightly full regression, manual suite/browser picker
.github/scripts/test_summary.py  testng-results.xml -> Markdown summary on the Actions run page
docker-compose.yml   Selenium Grid 4: hub + Chrome, Firefox and Edge nodes (4 sessions each)
```

## Design principles

- **Page Object Model**: locators and actions live in page classes, assertions live in tests.
- **Parallel by default**: suites run with `parallel="methods"` on 4 threads. Each thread gets its own browser from the
  `ThreadLocal<WebDriver>` in `DriverManager`, and per-test state (users to clean up, retry counters, random-data
  generators) is thread-confined too, so tests never see each other's data. A unit test proves the isolation with
  six concurrent fake drivers, and that a browser which crashes on `quit()` is still cleared from its pooled thread.
  `ParallelSuiteConfigurer` (a TestNG `IAlterSuiteListener`) lets a run change this without editing XML:
  `-Dparallel.mode=none` to debug serially, `-Dthread.count=8` on a bigger CI runner; invalid values stop the run
  before any test starts. The millisecond-fast unit tests are pinned to `parallel="none"`.
- **Cross-browser**: `cross-browser.xml` runs the same UI + hybrid smoke tests on Chrome, Firefox and Edge side by side
  (`parallel="tests"`, one thread per browser), with the browser passed to `BaseTest` as a suite parameter.
- **Local or Selenium Grid, one flag**: `-Dgrid.url=http://localhost:4444` sends every browser to the Selenium Grid
  started by `docker-compose.yml` (hub + Chrome, Firefox and Edge nodes); leaving it blank starts browsers locally.
  Tests and page objects don't change: `BaseTest` asks `DriverFactory` for a local driver or a `RemoteWebDriver`, and
  both are built from the same `optionsFor(browser, headless)`, so a test behaves the same in both places. The grid
  URL is validated before any session starts (`localhost:4444` without `http://` fails with the key name and an
  example), and an unreachable grid fails with its address and how to start it instead of a raw Selenium trace.
  Grid images are pinned to the Selenium version in `pom.xml`, and each node takes 4 sessions to match the suite's
  thread count.
- **Allure reports that explain failures on their own**: the Allure TestNG adapter records every test, and a failed
  UI test gets its screenshot, the page URL and the full page HTML attached, captured right after the test method and
  before `@AfterMethod` closes the browser (the last moment the Allure test case is still open). Every API call is
  attached as request + response through an `AllureRestAssured` filter in the shared request spec, so no test has to
  remember to log. The report's Environment widget shows the run's effective settings (URLs, browser, headless, local
  vs Grid, retry budget and the test data seed to replay it), written by a suite listener from the same config the
  tests read; the file is unit-tested by reading it back the way Allure does. Retried attempts appear in the test's
  *Retries* tab instead of disappearing, and the nested TestNG runs inside the retry unit tests are kept out of the
  report. Results go to `target/allure-results`, so `mvn clean` never mixes two runs in one report.
- **Explicit waits only**: no `Thread.sleep`, which keeps tests stable and fast.
- **Failure evidence**: a TestNG listener saves a screenshot to `screenshots/` the moment a test fails,
  before `@AfterMethod` closes the browser, and links it in the TestNG report.
- **Independent, self-cleaning tests**: each registration test creates a user with a unique email
  and deletes it afterwards, so tests can run in any order (or in parallel) and leave no data behind.
- **Rule-based assertions**: search tests assert properties ("every result contains the term") instead of
  hard-coded product lists, so they survive catalogue changes but still catch wrong results.
- **Consistency + golden records**: product details tests check that the details page agrees with the
  listing card that was clicked (no hard-coded data), plus a small set of well-known products field by field.
- **Components as page objects**: the "Added!" cart pop-up is its own `AddedToCartModal` class shared by the
  products and product details pages; waiting for it doubles as confirmation that the AJAX add-to-cart succeeded.
- **Arithmetic, not snapshots**: cart tests parse displayed prices (`PriceUtils`) and check line total = unit price × quantity,
  with expected prices taken from the listing card that was clicked.
- **End-to-end with self-cleaning users**: checkout tests register a fresh user, and an `@AfterMethod` deletes it
  whether the test passed or failed (held in a `ThreadLocal`, so it stays correct under `parallel="methods"`).
  The order review is checked against the cart the user actually built, and the total against the sum of line totals.
- **Safe test data**: payments use the standard 4111… test card with an always-future expiry, and `PaymentCard`
  masks the number in `toString()` so it never appears in full in logs or reports.
- **Data-driven from JSON**: scenarios such as search terms and golden product records live in
  `src/test/resources/testdata/*.json` and are read straight into model records by `JsonDataReader`. Adding a case
  means adding a JSON entry. Parsing is strict (unknown, missing or null fields fail with the file name), and
  browser-free unit tests validate every data file in milliseconds, before any browser starts.
- **API specs, not copy-paste**: every API test starts from one `RequestSpecification` and validates with shared
  `ResponseSpecification`s (status, `responseCode`, response-time budget), and logs request + response only when a check
  fails. The site always answers HTTP 200 with the real result in a `responseCode` field, and serves JSON as `text/html`;
  both quirks are handled once in `ApiSpecs`, so tests stay about behaviour.
- **One source of truth across layers**: API tests check the same golden products (`golden-products.json`) as the UI
  product details tests, so the API and the product page are held to the same data.
- **Self-cleaning API users**: account API tests create a unique user per test through `/createAccount` and delete it
  in an `@AfterMethod(alwaysRun = true)`, so every test is independent. Setup steps (`registerUser`) validate their own
  result and fail fast, while the calls under test return the raw response so the test states the expected outcome.
- **Hybrid API + UI tests**: preconditions are set up through the API (a user in well under a second instead of
  several seconds of form filling) and the behaviour is checked in the browser, or the other way round: a user created
  or renamed via the API logs in and is greeted correctly in the UI, and an account deleted in one layer is gone in the
  other. The create/always-delete lifecycle lives in one `ApiAccountFixture`, reused by composition from both the API
  and the hybrid base classes, since a test class can only extend one of them.
- **Retries that don't hide bugs**: a `RetryTransformer` listener attaches `RetryAnalyzer` to every test, so a failure
  caused by a slow page or a network blip on the shared demo site gets one more chance (`retry.max.count`, default 1,
  `-Dretry.max.count=0` turns it off). Each retry is logged as a warning and TestNG reports the failed attempt as
  skipped and retried, so flaky tests stay visible instead of silently passing. Deterministic tests opt out with
  `@NoRetry`, and a test that keeps failing still fails the run. The policy and the wiring are both unit tested,
  the latter by running deliberately flaky fixture tests through a nested TestNG run.
- **Random but reproducible test data**: every registered user gets a fresh, realistic profile from Datafaker
  (names, company, address, one of the site's supported countries, a 10-digit mobile, an adult date of birth), so the
  suite exercises many shapes of data instead of one hard-coded user. Generation is seeded: the run's seed is logged at
  start-up and `-Dtest.data.seed=<seed>` replays exactly the same profiles. Emails and passwords stay UUID-based and
  are never seeded, so a replay can't collide with accounts from the original run. Values are limited to characters
  the site displays unchanged, each thread gets its own generator, and "update profile" data is guaranteed to differ
  from the original in every field. Unit tests check 30 seeds against these rules in milliseconds.
- **CI that explains its own failures**: GitHub Actions runs the headless smoke suite on every push and pull request
  (fast feedback) and the full regression suite nightly at 02:00 IST, when the shared demo site is quietest. A manual
  *Run workflow* button picks any suite, browser and retry budget. Every step after the tests runs even when they fail:
  a small Python script turns `testng-results.xml` into a summary table on the run page (totals, each failed test with
  its error, retried attempts as flaky candidates), the Allure report is built and uploaded as an artifact, and failed
  runs also upload screenshots, logs and Surefire reports. A newer push cancels the run it makes obsolete, but never the
  nightly run; the workflow token is read-only.
- **Config over code**: environment, browser and timeouts come from properties and can be overridden with `-D` flags.

## Running the tests

Prerequisites: JDK 17+, Maven 3.9+, and Chrome, Firefox or Edge installed (or Docker, to run the browsers on Selenium Grid).

```bash
# Full suite
mvn clean test

# Smoke suite only (API + UI smoke tests)
mvn clean test -Dsuite=smoke

# API tests only (no browser needed)
mvn clean test -Dsuite=api

# Turn retries off (e.g. when hunting a flaky test)
mvn clean test -Dretry.max.count=0

# Replay the random test data of an earlier run (seed is logged as "Random test data seed: ...")
mvn clean test -Dtest.data.seed=8301477265093

# Different browser, headless
mvn clean test -Dbrowser=firefox -Dheadless=true

# Cross-browser smoke run (Chrome, Firefox and Edge in parallel)
mvn clean test -Dsuite=cross-browser -Dheadless=true

# Run serially while debugging, or with more threads on a bigger machine
mvn clean test -Dparallel.mode=none
mvn clean test -Dthread.count=8

# Run on the Selenium Grid in Docker instead of local browsers (Docker required, no browsers needed locally)
docker compose up -d --wait
mvn clean test -Dgrid.url=http://localhost:4444
mvn clean test -Dsuite=cross-browser -Dgrid.url=http://localhost:4444
docker compose down

# Allure report of the last run (results in target/allure-results)
mvn allure:serve             # build the report and open it in the browser
mvn allure:report            # or write it to target/site/allure-maven-plugin

# Include the positive login test (skipped when credentials are not supplied)
mvn clean test -Dtest.user.email=you@example.com -Dtest.user.password=secret
```

### In CI (GitHub Actions)

`.github/workflows/tests.yml` runs on push / pull request to `main` (smoke suite), nightly (full regression) and on
demand: **Actions → Tests → Run workflow**, then choose the suite, browser and retry count. Open a run to see the test
summary; the Allure report is under **Artifacts** (download, unzip, then open it with the Allure CLI, `allure open <folder>`, since the report needs a web server rather
than `file://`).

Credentials are never committed; tests that need them read optional keys and are skipped when the keys are absent.

## Roadmap

- [x] Project setup, config reader, driver factory, base classes
- [x] WaitUtils, ScreenshotUtil and TestNG listener (screenshot on failure)
- [x] LoginPage + login UI tests (form display, invalid credentials, browser validation, login/logout)
- [x] SignupPage + register user UI tests (full registration, account deletion, duplicate email)
- [x] ProductsPage + product search UI tests (catalogue listing, data-driven search, case-insensitivity, no results)
- [x] ProductDetailsPage + product details UI tests (listing/details consistency, golden-record data, quantity, product review)
- [x] CartPage + cart UI tests (empty cart, add from listing/details, quantity, duplicate add, remove items)
- [x] Checkout flow (guest login prompt, address details, order review vs cart, payment, order confirmation)
- [x] Data-driven tests from JSON test data (JsonDataReader, shared TestDataProviders, data-file unit tests)
- [x] REST Assured foundation + catalogue API tests (productsList, brandsList, unsupported methods, golden data)
- [x] searchProduct API tests (data-driven search, catalogue consistency, case-insensitivity, no results, missing parameter)
- [x] Account API tests (createAccount, verifyLogin valid/invalid/missing params, duplicate email, deleteAccount)
- [x] User profile API tests (getUserDetailByEmail round-trip, updateAccount persists every field, wrong-password update rejected, unknown/missing email)
- [x] Hybrid API + UI tests (API-created user logs in via UI, API profile update shown in UI, delete in one layer verified in the other)
- [x] Retry analyzer + annotation-transformer listener (config-driven budget, `@NoRetry` opt-out, retried attempts visible in logs and reports)
- [x] Randomised, seed-reproducible test data (Datafaker `TestDataFaker`, form-safe values, per-thread generators, unit-tested rules)
- [x] Parallel execution (`parallel="methods"`, `-Dparallel.mode` / `-Dthread.count` overrides, driver isolation unit-tested) + cross-browser smoke suite
- [x] Dockerized Selenium Grid (docker-compose hub + Chrome/Firefox/Edge nodes) + RemoteWebDriver support (`-Dgrid.url`, validated, unit-tested)
- [x] Allure reporting (failure screenshot + page URL/HTML, API request/response attachments, environment widget, unit-tested)
- [x] GitHub Actions CI (headless smoke on push/PR, nightly regression, manual suite picker, run summary, Allure + failure-evidence artifacts)
- [ ] README polish (architecture diagram, more badges, report screenshots)
