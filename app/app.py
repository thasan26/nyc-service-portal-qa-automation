"""
NYC Service Request Portal - system under test (SUT).

A small Flask app modeled on a city 311-style intake service. It exposes a
REST API and an accessible web form so the Java test suite can exercise
functional, API, UI and accessibility checks end to end.

Run:  python app/app.py            (http://localhost:5000)
Env:  QA_TEST_MODE=1 enables POST /api/test/reset for test-data management.
"""
import json
import os
import re
import threading
from datetime import datetime, timezone
from pathlib import Path

from flask import Flask, jsonify, redirect, render_template, request, url_for

BASE_DIR = Path(__file__).resolve().parent
SEED_FILE = BASE_DIR / "data" / "seed_requests.json"
ZIP_FILE = BASE_DIR / "data" / "nyc_zip_codes.json"

BOROUGHS = ["Bronx", "Brooklyn", "Manhattan", "Queens", "Staten Island"]
COMPLAINT_TYPES = [
    "Noise - Residential",
    "Street Light Condition",
    "Pothole",
    "Heat/Hot Water",
    "Illegal Parking",
    "Missed Collection",
    "Water Leak",
]
STATUSES = ["Open", "In Progress", "Closed"]
ALLOWED_TRANSITIONS = {"Open": {"In Progress", "Closed"}, "In Progress": {"Closed"}, "Closed": set()}

# Published NYC ZIP list by borough. A ZIP on a borough line can belong to two boroughs.
ZIPS_BY_BOROUGH = {b: set(z) for b, z in json.loads(ZIP_FILE.read_text(encoding="utf-8"))["boroughs"].items()}
NYC_ZIPS = set().union(*ZIPS_BY_BOROUGH.values())
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[A-Za-z]{2,}$")
DESC_MIN, DESC_MAX = 10, 500

app = Flask(__name__)
_lock = threading.Lock()
_store: dict[int, dict] = {}
_next_id = 1


def _now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def load_seed() -> None:
    global _next_id
    with _lock:
        _store.clear()
        for rec in json.loads(SEED_FILE.read_text(encoding="utf-8")):
            _store[rec["id"]] = dict(rec)
        _next_id = max(_store) + 1 if _store else 1


def validate(payload: dict) -> dict:
    """Return {field: message} for every invalid field (empty dict = valid)."""
    errors = {}
    ctype = (payload.get("complaint_type") or "").strip()
    borough = (payload.get("borough") or "").strip()
    desc = (payload.get("description") or "").strip()
    zip_code = str(payload.get("zip_code") or "").strip()
    email = (payload.get("contact_email") or "").strip()

    if not ctype:
        errors["complaint_type"] = "Complaint type is required."
    elif ctype not in COMPLAINT_TYPES:
        errors["complaint_type"] = "Complaint type is not recognized."
    if not borough:
        errors["borough"] = "Borough is required."
    elif borough not in BOROUGHS:
        errors["borough"] = "Borough must be one of the five NYC boroughs."
    if not desc:
        errors["description"] = "Description is required."
    elif not DESC_MIN <= len(desc) <= DESC_MAX:
        errors["description"] = f"Description must be {DESC_MIN}-{DESC_MAX} characters."
    if not zip_code:
        errors["zip_code"] = "ZIP code is required."
    elif zip_code not in NYC_ZIPS:
        errors["zip_code"] = "ZIP code must be a valid 5-digit NYC ZIP."
    elif borough in ZIPS_BY_BOROUGH and zip_code not in ZIPS_BY_BOROUGH[borough]:
        errors["zip_code"] = f"ZIP code {zip_code} is not in {borough}."
    if email and not EMAIL_RE.match(email):
        errors["contact_email"] = "Email address is not valid."
    return errors


def create_record(payload: dict) -> dict:
    global _next_id
    with _lock:
        rec = {
            "id": _next_id,
            "complaint_type": payload["complaint_type"].strip(),
            "borough": payload["borough"].strip(),
            "description": payload["description"].strip(),
            "zip_code": str(payload["zip_code"]).strip(),
            "contact_email": (payload.get("contact_email") or "").strip() or None,
            "status": "Open",
            "created_at": _now(),
            "updated_at": _now(),
        }
        _store[_next_id] = rec
        _next_id += 1
        return dict(rec)


def query(borough: str | None = None, status: str | None = None) -> list[dict]:
    rows = sorted(_store.values(), key=lambda r: r["id"])
    if borough:
        rows = [r for r in rows if r["borough"].lower() == borough.lower()]
    if status:
        rows = [r for r in rows if r["status"].lower() == status.lower()]
    return rows


# ---------------------------------------------------------------- REST API
@app.get("/health")
def health():
    return jsonify(status="ok", records=len(_store))


@app.get("/api/reference")
def reference():
    return jsonify(boroughs=BOROUGHS, complaint_types=COMPLAINT_TYPES, statuses=STATUSES)


@app.get("/api/requests")
def list_requests():
    borough = request.args.get("borough")
    status = request.args.get("status")
    if borough and borough not in BOROUGHS:
        return jsonify(error="validation_error", fields={"borough": "Unknown borough."}), 400
    if status and status not in STATUSES:
        return jsonify(error="validation_error", fields={"status": "Unknown status."}), 400
    rows = query(borough, status)
    return jsonify(count=len(rows), results=rows)


@app.get("/api/requests/<int:req_id>")
def get_request(req_id: int):
    rec = _store.get(req_id)
    if rec is None:
        return jsonify(error="not_found", message=f"Request {req_id} does not exist."), 404
    return jsonify(rec)


@app.post("/api/requests")
def post_request():
    if not request.is_json:
        return jsonify(error="unsupported_media_type", message="Body must be application/json."), 415
    payload = request.get_json(silent=True)
    if not isinstance(payload, dict):
        return jsonify(error="bad_request", message="Body must be a JSON object."), 400
    errors = validate(payload)
    if errors:
        return jsonify(error="validation_error", fields=errors), 400
    rec = create_record(payload)
    resp = jsonify(rec)
    resp.status_code = 201
    resp.headers["Location"] = f"/api/requests/{rec['id']}"
    return resp


@app.patch("/api/requests/<int:req_id>/status")
def patch_status(req_id: int):
    rec = _store.get(req_id)
    if rec is None:
        return jsonify(error="not_found", message=f"Request {req_id} does not exist."), 404
    if not request.is_json:
        return jsonify(error="unsupported_media_type", message="Body must be application/json."), 415
    payload = request.get_json(silent=True)
    if not isinstance(payload, dict):
        return jsonify(error="bad_request", message="Body must be a JSON object."), 400
    new_status = payload.get("status")
    if new_status not in STATUSES:
        return jsonify(error="validation_error", fields={"status": "Unknown status."}), 400
    if new_status not in ALLOWED_TRANSITIONS[rec["status"]]:
        return jsonify(error="invalid_transition",
                       message=f"Cannot move from {rec['status']} to {new_status}."), 409
    with _lock:
        rec["status"] = new_status
        rec["updated_at"] = _now()
    return jsonify(rec)


@app.post("/api/test/reset")
def reset():
    if os.environ.get("QA_TEST_MODE") != "1":
        return jsonify(error="forbidden", message="Reset is only available in test mode."), 403
    load_seed()
    return jsonify(status="reset", records=len(_store))


# ---------------------------------------------------------------- Web UI
@app.get("/")
def form_page():
    return render_template("form.html", boroughs=BOROUGHS, complaint_types=COMPLAINT_TYPES,
                           errors={}, values={})


@app.post("/submit")
def submit_form():
    values = {k: request.form.get(k, "") for k in
              ("complaint_type", "borough", "description", "zip_code", "contact_email")}
    errors = validate(values)
    if errors:
        return render_template("form.html", boroughs=BOROUGHS, complaint_types=COMPLAINT_TYPES,
                               errors=errors, values=values), 400
    rec = create_record(values)
    return redirect(url_for("confirmation", req_id=rec["id"]))


@app.get("/confirmation/<int:req_id>")
def confirmation(req_id: int):
    rec = _store.get(req_id)
    if rec is None:
        return render_template("not_found.html", req_id=req_id), 404
    return render_template("confirmation.html", rec=rec)


@app.get("/requests")
def requests_page():
    borough = request.args.get("borough") or None
    if borough and borough not in BOROUGHS:
        return render_template("requests.html", rows=[], boroughs=BOROUGHS, selected=None,
                               filter_error=f"{borough} is not a recognized borough."), 400
    return render_template("requests.html", rows=query(borough), boroughs=BOROUGHS, selected=borough)


load_seed()

if __name__ == "__main__":
    app.run(host="127.0.0.1", port=int(os.environ.get("PORT", 5000)))
