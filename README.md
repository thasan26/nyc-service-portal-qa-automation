# NYC Service Request Portal: QA Test Automation Framework

[![QA Pipeline](https://github.com/thasan26/nyc-service-portal-qa-automation/actions/workflows/qa-pipeline.yml/badge.svg)](https://github.com/thasan26/nyc-service-portal-qa-automation/actions/workflows/qa-pipeline.yml)
![Java](https://img.shields.io/badge/Java-17-blue) ![JUnit 5](https://img.shields.io/badge/JUnit-5-25A162) ![Selenium](https://img.shields.io/badge/Selenium-4-43B02A) ![REST Assured](https://img.shields.io/badge/REST%20Assured-5-orange) ![Postman](https://img.shields.io/badge/Postman-Newman-FF6C37) ![axe-core](https://img.shields.io/badge/axe--core-WCAG%202.1%20AA-7B2FBE) ![Azure DevOps](https://img.shields.io/badge/Azure%20DevOps-Pipelines-0078D7)

An end-to-end QA framework for a 311-style public service portal. It covers **functional, API, contract, UI, accessibility (WCAG 2.1 AA) and keyboard testing**, runs in **CI/CD**, and traces every test back to a requirement.

> The app under test (`app/`) is a small Flask service built for this project. It is not an official NYC service. The point of the repo is the test framework around it.

## Results at a glance

| Metric | Result |
|---|---|
| Requirements traced | **14** (REQ-01 to REQ-14) |
| Automated test cases (Java) | **39 test IDs → 73 executions** (parameterized), plus 4 defect regression tests (6 executions) |
| Postman / Newman assertions | **41 passed, 0 failed** |
| WCAG 2.1 AA violations (axe-core) | **0** across 6 pages and states |
| Keyboard-only journeys | Skip link, tab order, and full form submission |
| Defects found by exploratory testing | **4** (2 Major, 2 Minor), all fixed, each with repro steps and a regression test |
| CI/CD | GitHub Actions (parallel API / UI / a11y jobs) + Azure DevOps |

## See it

### The application under test

| Report form | Confirmation |
|---|---|
| ![Report an issue form](docs/images/01-report-form.png) | ![Confirmation page](docs/images/03-confirmation.png) |

### Accessible error handling (verified by TC-UI-010 to TC-UI-013)

The error summary is announced (`role="alert"`). Each invalid field gets `aria-invalid` and linked error text, input is kept, and the page title starts with "Error:".

![Form with accessible validation errors](docs/images/02-accessible-errors.png)

### Requests list with borough filter (TC-UI-020/021 check it against the API)

![Requests list filtered to Brooklyn](docs/images/04-requests-list.png)

### Keyboard accessibility: the first Tab reaches a visible skip link (TC-A11Y-010)

![Skip link focused after pressing Tab](docs/images/05-keyboard-skip-link.png)

### Automated accessibility scan: 0 WCAG 2.1 AA violations (TC-A11Y-001/002)

![axe-core results table](docs/images/06-axe-scan-results.png)

### Postman / Newman API regression: 16 requests, 19 assertions, 0 failures

![Newman regression run](docs/images/07-newman-regression.png)

### Data-driven validation: 11 invalid inputs from CSV, 22 assertions, 0 failures

![Newman data-driven run](docs/images/08-newman-data-driven.png)

A generated execution report with per-requirement status and defect analytics is in [docs/sample_execution_summary.md](docs/sample_execution_summary.md). The CI pipeline builds the same report on every run.

## How it fits together

```mermaid
flowchart LR
    D["Test data<br/>JSON · CSV · XML<br/>JSON Schemas"] --> S["Test suites<br/>REST Assured · Selenium POM<br/>axe-core · Postman"]
    S -->|HTTP + browser| A["System under test<br/>Flask API + web form"]
    S --> R["Results<br/>JUnit XML · Newman reports<br/>failure screenshots"]
    R --> B["build_report.py"]
    M["traceability_matrix.csv<br/>defect_log.csv"] --> B
    B --> O["Execution summary<br/>pass/fail per requirement<br/>defect analytics"]
```

### CI/CD pipeline (`.github/workflows/qa-pipeline.yml`)

```mermaid
flowchart LR
    P[Push / Pull request] --> N["Newman job<br/>regression + data-driven"]
    P --> JA["Java: API"]
    P --> JU["Java: UI"]
    P --> JX["Java: Accessibility"]
    N --> REP["Report job<br/>execution summary"]
    JA --> REP
    JU --> REP
    JX --> REP
    REP --> ART["Artifacts: JUnit XML, Newman HTML,<br/>failure screenshots, summary"]
```

`azure-pipelines.yml` runs the same stages in Azure DevOps and publishes all results to the **Tests** tab with `PublishTestResults@2`.

## What's inside

| Area | Details |
|---|---|
| **API tests** | REST Assured + JUnit 5: create, retrieve, filter, a 7-row status state-transition table, negative content types, boundary values |
| **Contract tests** | JSON Schema validation on every create, read and list response |
| **Data-driven tests** | Invalid inputs in **CSV**, valid payloads in **JSON**, reference data in **XML**; one CSV drives both JUnit and Postman |
| **UI tests** | Selenium 4 with the **Page Object Model**, explicit waits, UI-to-API consistency checks, screenshot + HTML capture on failure |
| **Accessibility** | axe-core WCAG 2.1 A/AA scans on every page and the error state; keyboard tests; manual screen-reader checklist |
| **QA artifacts** | [Test Strategy](docs/TEST_STRATEGY.md), [Test Plan](docs/TEST_PLAN.md) with estimates, [Traceability Matrix](docs/TRACEABILITY_MATRIX.md), [Defect Log](docs/DEFECT_LOG.md) |

## Defects found

| ID | Summary | Severity |
|---|---|---|
| DEF-001 | ZIP rule accepts non-NYC ZIPs (10901 Suffern, 11901 Riverhead) | Major |
| DEF-002 | ZIP not cross-checked against borough (requirement gap) | Major |
| DEF-003 | List page silently ignores an unknown borough filter | Minor |
| DEF-004 | Non-JSON PATCH returns misleading 400 instead of 415 | Minor |

Each has steps to reproduce, expected versus actual results, and a root cause in [docs/DEFECT_LOG.md](docs/DEFECT_LOG.md). All four are fixed in v1.0.1, and `DefectRegressionTest` checks each one on every run so it can't quietly come back.

## Project structure

```
app/                         System under test (Flask API + accessible web form, seeded data)
src/test/java/gov/nyc/qa/
  api/                       REST Assured tests + DefectRegressionTest (one test per logged defect)
  ui/                        Selenium tests
  ui/pages/                  Page Objects (ReportIssuePage, ConfirmationPage, RequestsPage)
  a11y/                      axe-core scans and keyboard navigation tests
  support/                   Test data loader (JSON/XML), screenshot-on-failure extension
  config/                    Environment config (base URL, headless, waits)
src/test/resources/
  testdata/                  valid_requests.json, invalid_requests.csv, complaint_types.xml
  schemas/                   JSON Schemas for the API contract
postman/                     Postman collections + environment
docs/                        Strategy, plan, traceability, defect log, screenshots
tools/build_report.py        Execution summary + requirement traceability + defect analytics
.github/workflows/           GitHub Actions pipeline
azure-pipelines.yml          Azure DevOps pipeline
```

## Run it locally

Prerequisites: Java 17+, Maven 3.9+, Python 3.10+, Google Chrome, Node 18+ (for Newman).

```bash
# 1. Start the app in test mode
pip install -r app/requirements.txt
QA_TEST_MODE=1 python app/app.py          # Windows PowerShell: $env:QA_TEST_MODE=1; python app/app.py

# 2. Java suite (in a second terminal)
mvn test                                   # everything
mvn test -Dgroups=smoke                    # fast gate
mvn test -Dgroups=api                      # API only
mvn test -Dgroups=ui -DexcludedGroups=a11y # UI only
mvn test -Dgroups=a11y                     # accessibility only
mvn test -Dheadless=false -Dgroups=ui      # watch the browser

# 3. Postman / Newman
npm install -g newman
newman run postman/NYC-Service-Portal.postman_collection.json -e postman/local.postman_environment.json
newman run postman/Validation-DataDriven.postman_collection.json -e postman/local.postman_environment.json \
  -d src/test/resources/testdata/invalid_requests.csv

# 4. Traceability and execution report
python tools/build_report.py --results target/surefire-reports --out reports/execution_summary.md
```

You can also import the two collections into the Postman app and run them with the Collection Runner.

## Test design highlights

- **Boundary values:** description at 9, 10, 500 and 501 characters; ZIP at 4 digits, letters and non-NYC ranges.
- **State-transition table:** every move between Open, In Progress and Closed, plus a check that a rejected move leaves the record unchanged.
- **Independent tests:** each test resets to 24 fixed seed records, so tests can run in any order.
- **Cross-layer checks:** UI results are compared with the API (for example, borough filter row counts).
- **Real bug found while capturing these screenshots:** invalid text inputs weren't getting the red error border, because a more specific CSS rule overrode it. The fix is in `app/static/style.css`.

## Author

**Tasfia Hasan**, B.S. Computer Science, The City College of New York · [LinkedIn](https://linkedin.com/in/thasan263000) · [GitHub](https://github.com/thasan26)
