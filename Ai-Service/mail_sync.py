import sys
import db
from mailer import open_server, build_message

MAILED_FILE = "mailed.txt"


def load_mailed():
    try:
        with open(MAILED_FILE, encoding="utf-8") as f:
            return {line.strip() for line in f if line.strip()}
    except FileNotFoundError:
        return set()


def mark_mailed(email):
    with open(MAILED_FILE, "a", encoding="utf-8") as f:
        f.write(email + "\n")


def students_with_companies():
    with db.connect() as conn, conn.cursor() as cur:
        cur.execute("""
            SELECT LOWER(s.email), s.name,
                   ARRAY_AGG(c.name ORDER BY c.id)
            FROM students s
            JOIN registrations r ON r.student_id = s.id
            JOIN companies c     ON c.id = r.company_id
            GROUP BY s.id
            ORDER BY s.id
        """)
        return cur.fetchall()


def run_mail_sync():
    mailed = load_mailed()
    pending = [row for row in students_with_companies() if row[0] not in mailed]
    if not pending:
        return 0, 0

    sent, failed = 0, 0
    server = open_server()
    try:
        for email, name, companies in pending:
            try:
                server.send_message(build_message(email, name, companies))
                mark_mailed(email)
                sent += 1
                print("  MAILED:", email, companies)
            except Exception as e:
                failed += 1
                print("  MAIL FAILED:", email, "->", e)
    finally:
        server.quit()
    return sent, failed


def mark_existing():
    """Mark everyone already in the DB as mailed, without sending."""
    for email, _, _ in students_with_companies():
        mark_mailed(email)
    print("Marked existing students as mailed.")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "mark-existing":
        mark_existing()
    else:
        sent, failed = run_mail_sync()
        print(f"sent={sent}  failed={failed}")