import os
import psycopg
from dotenv import load_dotenv

load_dotenv()


def connect():
    return psycopg.connect(
        host=os.getenv("DB_HOST", "localhost"),
        port=os.getenv("DB_PORT", "5432"),
        dbname=os.getenv("DB_NAME", "megajobfair_v2"),
        user=os.getenv("DB_USER"),
        password=os.getenv("DB_PASSWORD"),
    )


def load_lookups(conn):
    """Read the name -> id tables the validator needs."""
    with conn.cursor() as cur:
        cur.execute("SELECT name, id FROM courses")
        courses = dict(cur.fetchall())

        cur.execute("SELECT name, id FROM companies")
        companies = dict(cur.fetchall())

        cur.execute("SELECT company_id, course_id FROM company_courses")
        eligible = set(cur.fetchall())

    return courses, companies, eligible


def existing_emails(conn):
    """Emails already in the students table (lowercase)."""
    with conn.cursor() as cur:
        cur.execute("SELECT LOWER(email) FROM students")
        return {row[0] for row in cur.fetchall()}


def save_student(conn, clean):
    """
    Insert one student and their registrations in ONE transaction.
    Returns the new student id, or None if the email already exists.
    """
    with conn.transaction():
        with conn.cursor() as cur:
            cur.execute(
                """
                INSERT INTO students (name, email, phone, course_id, created_at)
                VALUES (%s, %s, %s, %s, NOW())
                ON CONFLICT (email) DO NOTHING
                RETURNING id
                """,
                (clean["name"], clean["email"], clean["phone"], clean["course_id"]),
            )
            row = cur.fetchone()
            if row is None:
                return None          # someone saved this email already
            student_id = row[0]

            for company_id in clean["company_ids"]:
                cur.execute(
                    """
                    INSERT INTO registrations (student_id, company_id, status)
                    VALUES (%s, %s, 'PENDING')
                    """,
                    (student_id, company_id),
                )
    return student_id


if __name__ == "__main__":
    with connect() as conn:
        courses, companies, eligible = load_lookups(conn)
        print("Courses:", len(courses), list(courses)[:5])
        print("Companies:", len(companies), list(companies)[:5])
        print("Eligible pairs:", len(eligible))
        print("Students already saved:", len(existing_emails(conn)))