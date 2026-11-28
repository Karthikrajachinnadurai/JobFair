import csv
import os
from datetime import datetime

from dotenv import load_dotenv

import db
from sheet_reader import read_rows
from validator import validate

load_dotenv()

BAD_ROWS_FILE = "bad_rows.csv"
SEND_MAIL = os.getenv("SEND_MAIL", "false").lower() == "true"


def run_sync():
    """One full pass: sheet -> validate -> database. Returns (saved, skipped, bad)."""
    _, records = read_rows()

    with db.connect() as conn:
        courses, companies, eligible = db.load_lookups(conn)
        already_saved = db.existing_emails(conn)

        saved = []
        skipped = 0
        bad = []

        for r in records:
            email = r["email"]

            # 1. Already saved in an earlier run -> skip
            if email in already_saved:
                skipped += 1
                continue

            # 2. Translate names -> ids, reject if a name doesn't exist
            clean, errors = validate(r, courses, companies, eligible)
            if errors:
                bad.append({"row": r["row_number"], "email": email,
                            "errors": "; ".join(errors)})
                continue

            # 3. Save student + registrations in one transaction
            student_id = db.save_student(conn, clean)
            if student_id is None:
                skipped += 1           # saved by someone else meanwhile
                continue

            already_saved.add(email)   # in case the same email appears again below
            saved.append({**clean, "student_id": student_id})

    write_bad_rows(bad)
    return saved, skipped, bad


def write_bad_rows(bad):
    """Rewrite the report every run, so it shows only current problems."""
    with open(BAD_ROWS_FILE, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["row", "email", "errors"])
        writer.writeheader()
        writer.writerows(bad)


def send_mails(saved):
    from mailer import send_confirmation
    for s in saved:
        try:
            send_confirmation(s["email"], s["name"], s["company_names"])
            print("  MAILED:", s["email"])
        except Exception as e:
            print("  MAIL FAILED:", s["email"], "->", e)


if __name__ == "__main__":
    saved, skipped, bad = run_sync()

    print(f"{datetime.now():%H:%M:%S}  saved={len(saved)}  skipped={skipped}  bad={len(bad)}")
    for s in saved:
        print("  SAVED:", s["email"], s["company_names"])
    for b in bad:
        print("  BAD  : row", b["row"], b["email"], "->", b["errors"])

    if SEND_MAIL and saved:
        send_mails(saved)