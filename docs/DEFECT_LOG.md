# Defect Log

Found through exploratory testing of v1.0.0 (December 2026). Machine-readable copy: [defect_log.csv](defect_log.csv). All four are fixed in v1.0.1. Each has a regression test in `src/test/java/gov/nyc/qa/api/DefectRegressionTest.java` that asserts the expected behaviour and runs with every API suite.

To run only the defect regression tests:

```bash
mvn test -Dtest=DefectRegressionTest
```

| ID | Title | Severity | Priority | Status | Requirement |
|---|---|---|---|---|---|
| DEF-001 | ZIP validation accepts ZIP codes outside NYC | Major | P2 | Fixed in v1.0.1 | REQ-02 |
| DEF-002 | ZIP not cross-checked against borough | Major | P3 | Fixed in v1.0.1 | REQ-02 |
| DEF-003 | List page silently ignores unknown borough filter | Minor | P3 | Fixed in v1.0.1 | REQ-09 |
| DEF-004 | Non-JSON PATCH returns misleading 400 instead of 415 | Minor | P4 | Fixed in v1.0.1 | REQ-12 |

---

## DEF-001: ZIP validation accepts ZIP codes outside New York City

- **Severity / Priority:** Major / P2
- **Component:** API validation (`app.py`, `ZIP_RE`)
- **Found by:** boundary analysis on the ZIP rule during exploratory testing

**Steps to reproduce**
1. `POST /api/requests` with `{"complaint_type":"Pothole","borough":"Queens","description":"Pothole near the corner here","zip_code":"10901"}`
2. Repeat with `11901`.

**Expected:** 400 with `fields.zip_code` ("ZIP code must be a valid 5-digit NYC ZIP.").
**Actual:** 201 Created. 10901 is Suffern (Rockland County) and 11901 is Riverhead (Suffolk County).

**Root cause:** the pattern `^1[01]\d{3}$` accepts every ZIP from 10000 to 11999, but NYC ZIPs fall only in 100xx to 104xx and 110xx to 116xx.
**Fix (v1.0.1):** ZIPs are checked against the NYC Health Department ZIP list in `app/data/nyc_zip_codes.json` instead of a range regex. ZIPs missing from that list, such as some PO-box-only ZIPs, are rejected.
**Impact:** requests from outside the City enter the queue and must be triaged by hand.

## DEF-002: ZIP code is not cross-checked against the selected borough

- **Severity / Priority:** Major / P3
- **Status:** Fixed in v1.0.1. The cause was a requirement gap: REQ-02 did not say whether ZIP and borough must agree. REQ-02 now requires it.

**Steps to reproduce:** `POST /api/requests` with `"borough":"Staten Island"` and `"zip_code":"10451"` (a Bronx ZIP).

**Expected:** 400 with a ZIP/borough mismatch message, or a documented decision that mismatches are allowed.
**Actual:** 201 Created; the request is routed to the wrong borough.
**Fix (v1.0.1):** the same ZIP list is grouped by borough, and a mismatch returns "ZIP code 10451 is not in Staten Island." ZIPs 10463 (Marble Hill) and 11370 (Rikers Island) are accepted for two boroughs.

## DEF-003: Requests page silently ignores an unknown borough filter

- **Severity / Priority:** Minor / P3
- **Component:** Web UI (`/requests`)

**Steps to reproduce:** open `/requests?borough=Newark`.

**Expected:** a message that the borough is not recognized, consistent with the API, which returns 400 for the same filter (TC-API-027).
**Actual:** the page shows every request ("26 requests found"), which reads as if Newark had 26 requests.

**Fix (v1.0.1):** the page returns 400 with "Newark is not a recognized borough." and lists no requests.

## DEF-004: PATCH /status with a non-JSON body returns a misleading 400

- **Severity / Priority:** Minor / P4
- **Component:** API error handling

**Steps to reproduce:** `PATCH /api/requests/1/status` with `Content-Type: text/plain` and body `status=Closed`.

**Expected:** 415 `unsupported_media_type`, the same as `POST /api/requests` (TC-API-005).
**Actual:** 400 `{"fields":{"status":"Unknown status."}}`, which suggests the status value is wrong when the real problem is the format.

**Fix (v1.0.1):** the endpoint checks the content type first, as `POST /api/requests` does.
