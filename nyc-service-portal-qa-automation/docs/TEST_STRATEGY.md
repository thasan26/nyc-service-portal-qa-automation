# Test Strategy: NYC Service Request Portal

| | |
|---|---|
| Document owner | Tasfia Hasan |
| Version | 1.0 (December 2026) |
| System under test | NYC Service Request Portal v1.0.0 (Flask REST API + server-rendered web form) |
| Related documents | [Test Plan](TEST_PLAN.md), [Traceability Matrix](TRACEABILITY_MATRIX.md), [Defect Log](DEFECT_LOG.md) |

## 1. Purpose

This strategy explains how the portal is tested before release, why each layer is tested the way it is, and what "ready to go live" means. The portal is a public-facing intake service, so a release must be functionally correct, accessible to residents using assistive technology, and safe to deploy repeatedly through CI/CD.

## 2. Quality goals

1. **Functional correctness.** Every requirement (REQ-01 to REQ-14) has at least one automated test, traced in the matrix.
2. **Accessibility.** Zero WCAG 2.1 A/AA violations from automated scans on every page and state, a keyboard-only path through every task, and manual screen-reader checks before each release.
3. **Reliability.** Tests are independent (data reset before each test), deterministic (seeded data, no sleeps) and fast enough to run on every pull request.
4. **Contract stability.** API responses are validated against a JSON Schema so changes that break consumers are caught early.

## 3. Test levels and approach

The suite follows the test pyramid: most checks run at the API layer, where they are fast and stable, and fewer run in the browser, where they are slower but prove the real user journey.

| Level | What it proves | Tooling | Volume |
|---|---|---|---|
| API functional and negative | Business rules, validation, status lifecycle, error codes | Java 17, JUnit 5, REST Assured | Largest |
| API contract | Response shape and types do not drift | JSON Schema (draft-04) via REST Assured | Every create/read/list test |
| API regression (cross-tool) | Same rules verified independently of the Java suite; usable by non-developers | Postman collections, Newman CLI | 2 collections, 41 assertions |
| Data-driven validation | Each validation rule, one bad field per row | CSV (JUnit `@CsvFileSource` and Newman `-d`) | 11 rows, shared by both tools |
| UI end-to-end | Real user journeys and UI/API consistency | Selenium 4 WebDriver, Page Object Model | Key journeys only |
| Accessibility (automated) | WCAG 2.1 A/AA rules on every page and error state | axe-core (Deque) for Selenium | Every page + error state |
| Accessibility (keyboard) | Skip link, logical tab order, keyboard-only submission | Selenium `Actions` | 3 tests |
| Accessibility (manual) | What automation cannot judge: screen-reader announcements, zoom, meaningful text | NVDA/VoiceOver, browser zoom | Checklist in Test Plan §8 |
| Exploratory | Gaps in requirements and edge cases | Charter-based sessions | Each release |

### Test design techniques used

- **Equivalence partitioning and boundary value analysis:** description length at 9, 10, 500 and 501 characters; ZIP code at 4 digits, letters and non-NYC ranges.
- **State-transition testing:** a full transition table for Open, In Progress and Closed (TC-API-031), including blocked moves and a check that a rejected move leaves data unchanged.
- **Data-driven testing:** invalid inputs live in `invalid_requests.csv`, valid inputs in `valid_requests.json` and reference data in `complaint_types.xml`, so new cases need no code change.
- **Cross-layer consistency:** UI tests check that what the browser shows matches what the API returns (TC-UI-002, TC-UI-021).

## 4. Test data management

- Seed data: 24 fixed records in `app/data/seed_requests.json` with a known spread across all boroughs and statuses, so expected counts are stable.
- Isolation: every test calls `POST /api/test/reset` first. The endpoint only exists when `QA_TEST_MODE=1` and returns 403 otherwise.
- External data files are validated as part of the run: if the API's reference lists drift from the XML source, TC-API-040/041 fail.

## 5. Environments and CI/CD

- **Local:** `python app/app.py`, then `mvn test` or `newman run`.
- **GitHub Actions** (`.github/workflows/qa-pipeline.yml`): a Newman job plus a Java matrix (api, ui, a11y) in parallel on every push and pull request; reports, screenshots and the traceability summary are uploaded as artifacts.
- **Azure DevOps** (`azure-pipelines.yml`): the same stages; `PublishTestResults@2` sends JUnit results into the Azure DevOps Tests tab so they can be linked to work items and Test Plans.

## 6. Defect management

Defects are logged in [DEFECT_LOG.md](DEFECT_LOG.md) with severity, priority, the affected requirement and steps to reproduce. Every open defect gets a regression test in `KnownDefectsTest` that asserts the **expected** behaviour. The test stays `@Disabled` until the fix ships, then it is enabled and moved into the regular suite, so the defect cannot quietly return.

| Severity | Meaning |
|---|---|
| Critical | Data loss, security exposure, or a core journey blocked with no workaround |
| Major | Wrong result or bad data accepted; workaround exists |
| Minor | Inconsistent or misleading behaviour; low impact |
| Trivial | Cosmetic |

## 7. Entry and exit criteria

**Entry:** the build deploys, `/health` returns ok, requirements for the release are in the matrix.

**Exit (go-live):**
- 100% of automated tests for High-priority requirements pass.
- 0 automated WCAG 2.1 A/AA violations; manual accessibility checklist completed.
- No open Critical defects; open Major defects accepted in writing by the product owner.
- Execution summary (`tools/build_report.py`) attached to the release sign-off.

## 8. Risks

| Risk | Mitigation |
|---|---|
| Automated accessibility scans catch only part of WCAG | Keyboard tests plus manual screen-reader checklist each release |
| UI tests are slower and more fragile | Kept to key journeys; explicit waits only; Page Objects isolate locator changes |
| Shared test environment data changes between runs | Reset endpoint and fixed seed data |
| Requirements ambiguity (e.g. ZIP/borough rule) | Raised as defects tagged "needs product decision" (DEF-002) |
