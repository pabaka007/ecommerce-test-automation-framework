# E-Commerce Test Automation Framework

[![Tests](https://github.com/pabaka007/ecommerce-test-automation-framework/actions/workflows/tests.yml/badge.svg)](https://github.com/pabaka007/ecommerce-test-automation-framework/actions/workflows/tests.yml)
![Java 17](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Selenium 4](https://img.shields.io/badge/Selenium-4.27-43B02A?logo=selenium&logoColor=white)
![TestNG](https://img.shields.io/badge/TestNG-7.10-FF7F00)
![REST Assured](https://img.shields.io/badge/REST%20Assured-5.5-2E7D32)
![Allure](https://img.shields.io/badge/report-Allure%202-6E3FF3)
![Selenium Grid on Docker](https://img.shields.io/badge/Selenium%20Grid-Docker-2496ED?logo=docker&logoColor=white)
[![Last commit](https://img.shields.io/github/last-commit/pabaka007/ecommerce-test-automation-framework)](https://github.com/pabaka007/ecommerce-test-automation-framework/commits/main)

A hybrid **UI + API** test automation framework for an e-commerce application
([automationexercise.com](https://automationexercise.com)), built with **Java 17, Selenium 4, TestNG and REST Assured**.
Page Object Model, thread-safe parallel browsers, local or Dockerized Selenium Grid execution, JSON-driven and
seed-reproducible random test data, retries that stay visible, Allure reports with failure evidence, and a GitHub
Actions pipeline.

**Contents:** [Architecture](#architecture) · [Test coverage](#test-coverage-at-a-glance) · [Tech stack](#tech-stack) ·
[Project structure](#project-structure) · [Design principles](#design-principles) · [Running the tests](#running-the-tests) ·
[Reports](#reports) · [Roadmap](#roadmap)

## Architecture

Tests only talk to page objects and API clients; they never touch `WebDriver`, URLs or JSON directly. The framework
layer owns browsers, configuration and waits, so the same test runs on a local browser or on Selenium Grid, and in
any order or thread.

```mermaid
flowchart TB
    subgraph TESTS["Test layer · src/test/java/com/pabaka/tests"]
        UI["ui/<br/>UI tests"]
        API["api/<br/>API tests"]
        HYB["hybrid/<br/>API + UI tests"]
        UNIT["unit/<br/>browser-free framework tests"]
        DATA[("testdata/*.json<br/>TestDataProviders")]
    end

    subgraph BASE["Base classes · tests/base"]
        BT["BaseTest<br/>browser per test"]
        BH["BaseHybridTest"]
        BA["BaseAccountApiTest"]
        FIX["ApiAccountFixture<br/>create + always delete users"]
    end

    subgraph FW["Framework layer · src/main/java/com/pabaka/framework"]
        PAGES["pages/<br/>Page Objects + BasePage waits"]
        CLIENTS["api/<br/>CatalogApiClient, AccountApiClient<br/>ApiSpecs request/response specs"]
        DRV["driver/<br/>DriverFactory, DriverManager ThreadLocal"]
        CFG["config/<br/>ConfigReader, qa.properties + -D overrides"]
        UTL["utils/<br/>WaitUtils, JsonDataReader, TestDataFaker"]
        LIS["listeners/ + retry/<br/>TestListener, RetryTransformer,<br/>ParallelSuiteConfigurer"]
    end

    subgraph RUN["Execution + reporting"]
        LOCAL["Local Chrome / Firefox / Edge"]
        GRID["Selenium Grid 4<br/>docker-compose"]
        SITE(["automationexercise.com<br/>web UI + /api"])
        ALLURE["Allure report<br/>screenshots, page HTML, API calls"]
        CI["GitHub Actions<br/>smoke on push, nightly regression"]
    end

    UI --> BT
    HYB --> BH
    API --> BA
    BH --> BT
    BH --> FIX
    BA --> FIX
    DATA -.-> UI
    DATA -.-> API

    BT --> DRV
    UI --> PAGES
    HYB --> PAGES
    FIX --> CLIENTS
    API --> CLIENTS
    UNIT -.-> FW

    PAGES --> UTL
    DRV --> CFG
    CLIENTS --> CFG

    DRV -->|"grid.url blank"| LOCAL
    DRV -->|"-Dgrid.url=..."| GRID
    LOCAL --> SITE
    GRID --> SITE
    CLIENTS -->|"REST Assured"| SITE

    LIS --> ALLURE
    CI -->|"mvn test -Dsuite=..."| TESTS
    CI --> ALLURE
```

### A hybrid test, step by step

Preconditions are created through the API (fast and reliable), the behaviour is checked in the browser, and clean-up
runs whether the test passed or failed:

```mermaid
sequenceDiagram
    autonumber
    participant T as HybridAccountTest
    participant F as ApiAccountFixture
    participant A as AccountApiClient
    participant P as LoginPage / HomePage
    participant S as automationexercise.com

    T->>F: registerNewUser() — random Datafaker profile, unique email
    F->>A: registerUser(user)
    A->>S: POST /api/createAccount
    S-->>A: responseCode 201
    T->>P: loginAs(email, password) in the browser
    P->>S: browser session via DriverManager
    S-->>P: "Logged in as <name>"
    T->>P: getLoggedInUsername() equals the API user's name
    Note over T,F: @AfterMethod(alwaysRun = true)
    F->>A: cleanUp() → deleteAccount(email, password)
    A->>S: DELETE /api/deleteAccount
```

## Test coverage at a glance

| Layer | Classes | `@Test` methods | What it covers |
|---|---|---|---|
| UI (`tests/ui`) | 13 | 45 | Home page, Test Cases page (accordion), page scrolling (back-to-top arrow and mouse wheel), login, registration, product search, category / brand navigation, product details, cart, end-to-end checkout, invoice download, contact form (confirm dialog + file upload), footer newsletter subscription, recommended items carousel |
| API (`tests/api`) | 5 | 28 | productsList, brandsList, searchProduct, createAccount / verifyLogin / updateAccount / getUserDetailByEmail / deleteAccount, JSON Schema contracts for success and error responses |
| Hybrid (`tests/hybrid`) | 3 | 9 | User created, renamed or deleted via the API, verified in the UI (and the reverse); category / brand listings and sidebar counts checked against the catalogue API; guest cart kept across login (search results, checkout login prompt) |
| Unit (`tests/unit`) | 10 | 55 | Framework itself: JSON test data, random data rules, retry policy, driver isolation, parallel overrides, Grid URL, Allure environment, download headers, test case heading parser, JSON schemas accept valid and reject breaking bodies |

Several methods are data-driven (`@DataProvider` over JSON files), so the number of executed test cases is higher.
UI, API and hybrid tests are tagged `smoke` or `regression` (unit tests: `unit`), and the suite XMLs select by group.

## Tech stack

| Area | Tool |
|---|---|
| Language / build | Java 17, Maven |
| UI automation | Selenium 4 (Selenium Manager for drivers) |
| Test runner | TestNG |
| API automation | REST Assured 5 (shared request/response specs, Jackson-mapped records, JSON Schema validation) |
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
│   ├── api/       ApiSpecs (shared request/response specs), ApiSchemas (JSON Schema contracts), ApiEndpoints,
│   │              CatalogApiClient (list + search),
│   │              AccountApiClient (create / verify login / update / get details / delete),
│   │              models/ – API response records (ApiProduct, ApiBrand, ApiUser, ...)
│   ├── config/    ConfigReader – env-based config with -D overrides
│   ├── downloads/ BrowserSessionDownloader (fetch a download with the browser's session), DownloadedFile,
│   │              ContentDisposition (file name from the header, path parts stripped)
│   ├── driver/    DriverFactory (local or Selenium Grid, shared browser options), DriverManager (ThreadLocal),
│   │              BrowserType, GridUrl (validated grid.url: blank = local)
│   ├── listeners/ TestListener – lifecycle logging + failure evidence (screenshot, page source) for TestNG and Allure;
│   │              ParallelSuiteConfigurer – -Dparallel.mode / -Dthread.count override the suite XML;
│   │              AllureEnvironmentListener – writes the run's effective settings into the Allure results
│   ├── models/    Test-data models (UserAccount, ProductSummary, ProductDetails, CartItem, AddressDetails, PaymentCard, ContactMessage,
│   │              CategoryFilter, BrandEntry records)
│   ├── pages/     Page Objects (BasePage with explicit-wait helpers, ProductListingPage shared by product grids,
│   │              CatalogSidebar component for the Category / Brands sidebar,
│   │              SubscriptionFooter component for the site-wide newsletter box,
│   │              RecommendedItemsCarousel component – pauses auto-rotation, waits out slide transitions)
│   ├── reporting/ AllureAttachments (failure screenshot, page URL + HTML), AllureEnvironment (report environment widget)
│   ├── retry/     RetryAnalyzer (config-driven retry budget), RetryTransformer (applies it to every test), @NoRetry opt-out
│   └── utils/     WaitUtils (explicit waits), ViewportUtils (is it on screen? scroll position), ScreenshotUtil,
│                  TestDataUtils (unique test data), PriceUtils,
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
    │              grid URL validation + browser options, Allure environment file, Content-Disposition parsing);
    │              unit/fixtures/ – deliberately failing tests run only inside a nested TestNG run
    └── resources
        ├── config/qa.properties
        ├── testdata/        JSON test data (search terms, golden products, sidebar categories and brands)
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
  File uploads work on the Grid too: every remote session gets a `LocalFileDetector`, which ships the local file to
  the node before `sendKeys(path)` reaches the browser.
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
- **Native dialogs and file uploads**: the Contact Us page object closes the site's JavaScript `confirm()` itself
  (`submitAndConfirm()` / `submitAndDismiss()`) and returns its text for the test to assert, so no test is ever left
  blocked by an open dialog. Attachments are sent with `sendKeys(absolutePath)` to the file input (never by opening
  the OS file picker), using a temp file the test creates and deletes, so no binary fixtures live in the repository.
- **Page components and API-backed UI oracles**: the Category / Brands sidebar appears on several pages, so it is
  one `CatalogSidebar` component reached through `sidebar()` instead of locators copied into each page. The product
  grid shared by All Products, category and brand listings lives in an abstract `ProductListingPage`; the filtered
  listings are a sibling of `ProductsPage`, not a subclass, so a search method they cannot support does not exist on
  them. The accordion waits for Bootstrap's `.in` class (animation finished) before clicking a sub-category, and
  navigation waits for the old heading to go stale. `HybridCatalogTest` computes the expected listing and sidebar
  counts from `GET /productsList` at run time, so the UI is checked against the API instead of a hard-coded list.
- **File downloads without a downloads folder**: the order invoice is fetched by `BrowserSessionDownloader`, which
  copies the logged-in browser's cookies and `User-Agent` into a REST Assured request for the link's URL. The server
  sees the same user, and the test checks the file in memory: offered as an attachment, a `.txt` name, the amount
  paid and the customer's name. Clicking the link would save the file on the machine running the browser, which on
  Selenium Grid is a Docker node the test can't read, so this works identically locally and on the Grid, with no
  download directory to configure, poll or clean. The file name comes from `ContentDisposition`, which handles plain,
  quoted and RFC 5987 encoded headers and strips directory parts (`../../etc/passwd` becomes `passwd`); the invoice is
  attached to the Allure report, without the session cookie.
- **Scroll checks that test the viewport, not the DOM**: `isDisplayed()` is still `true` for an element scrolled far
  off-screen, so it cannot prove a scroll happened. `ViewportUtils` asks the browser for the element's
  `getBoundingClientRect()` against the window size, and `ScrollTest` scrolls with Selenium 4 wheel actions
  (`Actions.scrollToElement` / `scrollByAmount`) instead of `window.scrollTo`, so the page gets real scroll events,
  which is what makes the site's back-to-top arrow appear. The arrow's animated scroll is awaited with
  `WaitUtils.waitUntil(..., "page back at the top")`, never a sleep.
- **Animated accordions read only at rest**: `TestCasesPage` treats a Bootstrap panel as open only when it has
  `.in` and no `.collapsing` class, and as closed only once it is hidden and not animating, so steps are never read
  from a half-open panel and a heading is never clicked mid-animation. Panels are found from each heading's
  `href="#collapseN"` after matching the "Test Case N:" number, not guessed from N, and the heading text is parsed by
  a unit-tested `TestCaseEntry.parse()` that skips anything that is not a scenario.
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
- **Contract tests with JSON Schema**: typed records ignore unknown fields and Jackson turns a missing one into `null`,
  so a functional test can stay green while the response shape drifts. `ApiContractTest` validates each raw body
  against a schema in `src/main/resources/schemas` (required fields, types, formats such as `Rs. 500`), for errors
  too. The schemas are tolerant readers (extra fields allowed, so additive changes are not regressions), and
  `ApiSchemasTest` proves offline that each one rejects the breaking changes it exists to catch.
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

## Reports

| Report | Where | What it shows |
|---|---|---|
| Allure | `mvn allure:serve` locally; `allure-report-<suite>-<run>` artifact on every CI run | Every test with its result and duration, retries in a *Retries* tab, failed UI tests with screenshot + page URL + page HTML, every API call as request/response, an Environment widget with the run's settings and test data seed |
| CI run summary | The GitHub Actions run page | Totals, each failed test with its error, retried attempts flagged as flaky candidates |
| Failure evidence | `screenshots/`, `logs/` locally; `failure-evidence-<suite>-<run>` artifact when a CI run fails | PNG per failed UI test (linked in the TestNG report), Log4j2 log of the run |
| TestNG / Surefire | `target/surefire-reports/` | Raw `testng-results.xml` (input for the CI summary) |

> 📸 Report screenshots will be added here from a real nightly run (`docs/images/`), rather than mock-ups.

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
- [x] README polish (Mermaid architecture + hybrid-test sequence diagrams, badges, coverage table, reports guide)
- [x] Contact Us form UI tests (JavaScript confirm accept/dismiss, file upload via `sendKeys`, Grid-ready `LocalFileDetector`)
- [x] Category / brand navigation (`CatalogSidebar` component, shared `ProductListingPage`, listings and sidebar counts verified against the catalogue API)
- [x] Footer newsletter subscription (`SubscriptionFooter` component reused from home and cart pages, async success banner, browser email validation)
- [x] Recommended items carousel (`RecommendedItemsCarousel` component: hover-to-pause, transition-aware waits, arrow navigation with wrap-around, add to cart from a hidden slide, prices checked against the catalogue API)
- [x] Download invoice after purchase (`BrowserSessionDownloader` reuses the browser session over HTTP, Grid-safe; `ContentDisposition` parser unit-tested)
- [x] Scroll up / down (`ViewportUtils` viewport + scroll-position checks, Selenium 4 wheel actions, back-to-top arrow shown/hidden, scroll up with and without the arrow)
- [x] Cart kept across login (`HybridCartTest`: every search result added as a guest via `addAllToCart()` survives login; guest sent to log in by the checkout prompt checks out the same cart, quantity included)
- [x] Test Cases page (`TestCasesPage` accordion: header and hero entry points, scenarios numbered 1..N with unique titles, expand to read steps and collapse, `TestCaseEntry` heading parser unit-tested)
- [x] API contract tests (`ApiSchemas` + JSON Schema files for product, brand, user detail and error bodies; tolerant-reader schemas unit-tested against valid and breaking payloads)
- [ ] Allure report screenshots from a real nightly CI run
