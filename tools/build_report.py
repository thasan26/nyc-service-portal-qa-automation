#!/usr/bin/env python3
"""
Builds a test execution summary with requirement traceability and defect analytics.

Reads every JUnit-style XML file under --results (Maven Surefire reports and Newman
--reporters junit output), maps each test case to requirements through the test IDs
in docs/traceability_matrix.csv, and writes a Markdown report.

Usage:
    python tools/build_report.py --results target/surefire-reports --out reports/execution_summary.md
"""
import argparse
import csv
import re
import xml.etree.ElementTree as ET
from collections import Counter, defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MATRIX = ROOT / "docs" / "traceability_matrix.csv"
DEFECTS = ROOT / "docs" / "defect_log.csv"
TEST_ID = re.compile(r"\b(TC-(?:API|UI|A11Y)-\d{3}|DEF-\d{3})\b")


def load_results(results_dir: Path) -> list[dict]:
    """Return one row per executed test case: id, name, source, outcome."""
    rows = []
    for xml_file in sorted(results_dir.rglob("*.xml")):
        try:
            root = ET.parse(xml_file).getroot()
        except ET.ParseError:
            continue
        if root.tag not in ("testsuite", "testsuites"):
            continue
        source = "Postman/Newman" if "newman" in str(xml_file).lower() else "Java/JUnit"
        for case in root.iter("testcase"):
            name = case.get("name", "")
            if case.find("failure") is not None or case.find("error") is not None:
                outcome = "failed"
            elif case.find("skipped") is not None:
                outcome = "skipped"
            else:
                outcome = "passed"
            match = TEST_ID.search(name) or TEST_ID.search(case.get("classname", ""))
            rows.append({"id": match.group(1) if match else None, "name": name,
                         "source": source, "outcome": outcome, "file": xml_file.name})
    return rows


def load_csv(path: Path) -> list[dict]:
    with path.open(newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def pct(part: int, whole: int) -> str:
    return f"{(100 * part / whole):.1f}%" if whole else "n/a"


def build(results_dir: Path) -> str:
    results = load_results(results_dir)
    matrix = load_csv(MATRIX)
    defects = load_csv(DEFECTS)

    by_id = defaultdict(Counter)
    for r in results:
        if r["id"]:
            by_id[r["id"]][r["outcome"]] += 1

    totals = Counter(r["outcome"] for r in results)
    executed = totals["passed"] + totals["failed"]
    by_source = defaultdict(Counter)
    for r in results:
        by_source[r["source"]][r["outcome"]] += 1

    out = ["# Test Execution Summary", "",
           f"Generated {datetime.now(timezone.utc):%Y-%m-%d %H:%M UTC} from `{results_dir}`", ""]

    verdict = "PASS" if totals["failed"] == 0 and executed > 0 else ("NO RESULTS" if executed == 0 else "FAIL")
    out += ["## Overall", "",
            f"**Verdict: {verdict}**  |  {executed} executed, {totals['passed']} passed, "
            f"{totals['failed']} failed, {totals['skipped']} skipped  |  pass rate {pct(totals['passed'], executed)}", "",
            "| Source | Passed | Failed | Skipped |", "|---|---:|---:|---:|"]
    for source, c in sorted(by_source.items()):
        out.append(f"| {source} | {c['passed']} | {c['failed']} | {c['skipped']} |")
    out.append("")

    # Requirement traceability
    covered = 0
    out += ["## Requirement Traceability", "",
            "| Req | Priority | Mapped tests | Passed | Failed | Skipped | Status |",
            "|---|---|---|---:|---:|---:|---|"]
    for req in matrix:
        ids = [t.strip() for t in req["test_ids"].split(";") if t.strip()]
        auto_ids = [t for t in ids if t.startswith("TC-")]
        c = Counter()
        for t in auto_ids:
            c.update(by_id.get(t, Counter()))
        manual = [t for t in ids if t.startswith("MAN-")]
        if c["failed"]:
            status = "FAIL"
        elif c["passed"]:
            status = "PASS" + (" (+ manual checks)" if manual else "")
            covered += 1
        else:
            status = "NOT RUN"
        out.append(f"| {req['req_id']} | {req['priority']} | {len(auto_ids)} auto, {len(manual)} manual "
                   f"| {c['passed']} | {c['failed']} | {c['skipped']} | {status} |")
    out += ["", f"Requirements with passing automated coverage: **{covered}/{len(matrix)} "
                f"({pct(covered, len(matrix))})**", ""]

    unmapped = sorted({r["name"] for r in results if not r["id"]})
    if unmapped:
        out += ["Test cases with no test ID (add one so they trace to a requirement):", ""]
        out += [f"- {n}" for n in unmapped[:20]] + [""]

    failed = [r for r in results if r["outcome"] == "failed"]
    out += ["## Failures", ""]
    out += [f"- `{r['id'] or '?'}` {r['name']} ({r['source']}, {r['file']})" for r in failed] or ["None."]
    out.append("")

    # Defect analytics
    out += ["## Defect Analytics", "",
            f"{len(defects)} logged, {sum(1 for d in defects if d['status'].startswith('Open'))} open", "",
            "| Severity | Count |", "|---|---:|"]
    for sev, n in Counter(d["severity"] for d in defects).most_common():
        out.append(f"| {sev} | {n} |")
    out += ["", "| Component | Count |", "|---|---:|"]
    for comp, n in Counter(d["component"] for d in defects).most_common():
        out.append(f"| {comp} | {n} |")
    out += ["", "| Defect | Severity | Status | Requirement | Regression test result |", "|---|---|---|---|---|"]
    for d in defects:
        c = by_id.get(d["defect_id"], Counter())
        test_state = ("skipped (known open)" if c["skipped"] else
                      ("passing (ready to close)" if d["status"].startswith("Open") else "passing") if c["passed"] else
                      "failing" if c["failed"] else "not run")
        out.append(f"| {d['defect_id']} | {d['severity']} | {d['status']} | {d['requirement']} | {test_state} |")
    out.append("")
    return "\n".join(out)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[1])
    parser.add_argument("--results", type=Path, default=ROOT / "target" / "surefire-reports")
    parser.add_argument("--out", type=Path, default=ROOT / "reports" / "execution_summary.md")
    args = parser.parse_args()
    report = build(args.results)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(report, encoding="utf-8")
    print(f"Wrote {args.out}")


if __name__ == "__main__":
    main()
