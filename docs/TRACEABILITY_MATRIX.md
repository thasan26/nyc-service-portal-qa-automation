# Requirements Traceability Matrix

Maps every requirement to the tests that verify it. Source of truth: [traceability_matrix.csv](traceability_matrix.csv), which `tools/build_report.py` reads after each run to report pass/fail per requirement.

| Req | Requirement | Priority | Risk | Test cases | Test type | Automated |
|---|---|---|---|---|---|---|
| REQ-01 | A resident can submit a valid service request through the API; it is stored with status Open and a Location header | High | High | TC-API-001, TC-API-002, TC-API-003, TC-API-004 | API (Java + Postman) | Yes |
| REQ-02 | Every field is validated (required fields; known complaint type; one of 5 boroughs; description 10-500 chars; NYC ZIP that matches the borough; optional valid email) with a field-level message | High | High | TC-API-010, TC-API-011, TC-API-012, TC-API-013, DEF-001, DEF-002 | API data-driven (CSV) + boundary | Yes |
| REQ-03 | A request can be retrieved by ID; unknown IDs return 404 | High | Medium | TC-API-021, TC-API-022 | API | Yes |
| REQ-04 | Requests can be listed and filtered by borough and status; unknown filter values are rejected | Medium | Medium | TC-API-023, TC-API-024, TC-API-025, TC-API-026, TC-API-027 | API | Yes |
| REQ-05 | Status follows Open -> In Progress -> Closed (or Open -> Closed); Closed is terminal; invalid moves return 409 without changing data | High | High | TC-API-030, TC-API-031, TC-API-032, TC-API-033, TC-API-034, DEF-004 | API state-transition | Yes |
| REQ-06 | Reference lists (boroughs and complaint types) match the published reference data | Medium | Low | TC-API-040, TC-API-041 | API vs XML source | Yes |
| REQ-07 | A resident can submit the web form and sees a confirmation with the request number and details; the request is persisted | High | High | TC-UI-001, TC-UI-002, TC-UI-003 | UI end-to-end (Selenium) | Yes |
| REQ-08 | Form errors are shown in an announced summary and inline; fields are marked aria-invalid; input is preserved; summary links move focus | High | High | TC-UI-010, TC-UI-011, TC-UI-012, TC-UI-013 | UI | Yes |
| REQ-09 | The requests page lists requests and filters by borough consistently with the API | Medium | Medium | TC-UI-020, TC-UI-021, DEF-003 | UI + API cross-check | Yes |
| REQ-10 | All pages and states meet WCAG 2.1 A/AA automated checks | High | High | TC-A11Y-001, TC-A11Y-002, MAN-A11Y-01, MAN-A11Y-02, MAN-A11Y-03 | Accessibility (axe-core) + manual | Partial |
| REQ-11 | The form is fully keyboard operable with a skip link and logical tab order | High | High | TC-A11Y-010, TC-A11Y-011, TC-A11Y-012 | Accessibility keyboard | Yes |
| REQ-12 | Non-JSON or non-object request bodies are rejected with clear errors (415 / 400) | Medium | Low | TC-API-005, TC-API-006, DEF-004 | API negative | Yes |
| REQ-13 | API responses conform to the published JSON schema contract | High | Medium | TC-API-001, TC-API-021, TC-API-023 | API contract (JSON Schema) | Yes |
| REQ-14 | Service health endpoint reports status for monitoring and pipeline gating | Low | Low | TC-API-020 | API smoke | Yes |

**Prefixes:** `TC-API` REST Assured and Postman, `TC-UI` Selenium, `TC-A11Y` axe-core and keyboard, `MAN-A11Y` manual checklist (Test Plan §8), `DEF` regression test for a logged defect.
