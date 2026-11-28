import os
from dotenv import load_dotenv

load_dotenv()

# --- Google Sheet ---
SHEET_ID = os.getenv("SHEET_ID")
WORKSHEET_GID = int(os.getenv("WORKSHEET_GID", "760066391"))
CREDENTIALS_FILE = "credentials.json"

# --- How to find each column ---
# A header belongs to a field if, after .strip().lower(),
# it starts with any of the keywords listed for that field.
COLUMN_KEYWORDS = {
    "timestamp":     ("timestamp",),
    "email":         ("email address",),   # Google's verified email, NOT the "Email:" question
    "name":          ("name",),
    "phone":         ("phone",),
    "qualification": ("highest qualification",),
    "companies":     ("companies", "select up to 5"),
}

# Fields where the sheet must have exactly one column
SINGLE_FIELDS = ("timestamp", "email", "name", "phone", "qualification")

# Field that may have many columns (one per qualification section)
MULTI_FIELDS = ("companies",)

# --- Validation rules ---
PHONE_REGEX = r"^[6-9][0-9]{9}$"
MIN_COMPANIES = 1
MAX_COMPANIES = 5
COMPANY_SEPARATOR = ", "
TIMESTAMP_FORMAT = "%d/%m/%Y %H:%M:%S"
CHECK_ELIGIBILITY = False 