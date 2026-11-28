import csv
import json
from datetime import datetime

import db
from sheet_reader import read_rows
from validator import validate

BAD_ROWS_FILE = "bad_rows.csv"
STATE_FILE = "sync_state.json"


def load_state():
    try:
        with open(STATE_FILE, encoding="utf-8") as f:
            return json.load(f)
    except FileNotFoundError:
        return {"next_row": 2}


def save_state(state):
    with open(STATE_FILE, "w", encoding="utf-8") as f:
        json.dump(state, f)


def run_sync(full=False):
    """
    full=False: read only rows not processed before (normal, every 15 s)
    full=True : read the whole sheet (on startup / "Sync now"), catches fixed bad rows
    """
    state = load_state()
    start_row = 2 if full else state["next_row"]
    _, records = read_rows(start_row)

    saved, skipped, bad = [], 0, []

    with db.connect() as conn:
        courses, companies, eligible = db.load_lookups(conn)
        already_saved = db.existing_emails(conn) if full else set()

        for r in records:
            if r["email"] in already_saved:          # only used in a full scan
                skipped += 1
                continue

            clean, errors = validate(r, courses, companies, eligible)
            if errors:
                bad.append({"row": r["row_number"], "email": r["email"],
                            "errors": "; ".join(errors)})
                continue

            student_id = db.save_student(conn, clean)   # ON CONFLICT protects duplicates
            if student_id is None:
                skipped += 1
            else:
                saved.append({**clean, "student_id": student_id})

    if records:
        state["next_row"] = records[-1]["row_number"] + 1
        save_state(state)

    write_bad_rows(bad, full)
    return saved, skipped, bad


def write_bad_rows(bad, full):
    """Full scan: rewrite the file. Normal run: add new bad rows at the end."""
    mode = "w" if full else "a"
    with open(BAD_ROWS_FILE, mode, newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["row", "email", "errors"])
        if full or f.tell() == 0:
            writer.writeheader()
        writer.writerows(bad)


if __name__ == "__main__":
    import sys
    full = len(sys.argv) > 1 and sys.argv[1] == "full"
    saved, skipped, bad = run_sync(full)
    print(f"{datetime.now():%H:%M:%S}  full={full}  saved={len(saved)}  "
          f"skipped={skipped}  bad={len(bad)}")
    for s in saved:
        print("  SAVED:", s["email"], s["company_names"])
    for b in bad:
        print("  BAD  : row", b["row"], b["email"], "->", b["errors"])