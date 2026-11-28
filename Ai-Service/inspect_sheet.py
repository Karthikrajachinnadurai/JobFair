import os
import gspread
from dotenv import load_dotenv

load_dotenv()
sheet_id = os.getenv("SHEET_ID")

client = gspread.service_account(filename="credentials.json")
worksheet = client.open_by_key(sheet_id).sheet1

rows = worksheet.get_all_values()

print("HEADERS:")
for index, header in enumerate(rows[0]):
    print(index, "->", header)

print("\nSAMPLE ROWS:")
for row in rows[1:4]:
    print(row)