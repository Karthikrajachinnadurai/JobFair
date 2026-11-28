import os
import smtplib
from email.message import EmailMessage
from dotenv import load_dotenv

load_dotenv()

SMTP_HOST = os.getenv("SMTP_HOST", "smtp.gmail.com")
SMTP_PORT = int(os.getenv("SMTP_PORT", "465"))
SMTP_USER = os.getenv("SMTP_USER")
SMTP_PASSWORD = os.getenv("SMTP_PASSWORD")
MAIL_FROM = os.getenv("MAIL_FROM", SMTP_USER)
TEST_EMAIL = os.getenv("TEST_EMAIL")      # if set, every mail goes here instead


def open_server():
    """Log in once; reuse the connection for many mails."""
    if SMTP_PORT == 465:
        server = smtplib.SMTP_SSL(SMTP_HOST, SMTP_PORT, timeout=30)
    else:
        server = smtplib.SMTP(SMTP_HOST, SMTP_PORT, timeout=30)
        server.starttls()
    server.login(SMTP_USER, SMTP_PASSWORD)
    return server


def build_message(to_email, name, companies):
    msg = EmailMessage()
    msg["Subject"] = "MegaJobFair - Your registration is confirmed"
    msg["From"] = MAIL_FROM
    msg["To"] = TEST_EMAIL or to_email

    lines = "\n".join(f"  {i}. {c}" for i, c in enumerate(companies, 1))
    body = (
        f"Hi {name},\n\n"
        f"You have registered for these companies:\n\n"
        f"{lines}\n\n"
        f"Please visit these companies at the venue.\n"
        f"Your choices are final. If a company is absent, please go to the help desk.\n\n"
        f"All the best!\n"
        f"MegaJobFair Team"
    )
    if TEST_EMAIL:
        body += f"\n\n[TEST MODE - real recipient: {to_email}]"
    msg.set_content(body)
    return msg