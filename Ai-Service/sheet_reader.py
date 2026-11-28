import gspread
import config


def find_columns(headers):
    """Map each field name to its column index (a list for multi fields)."""
    found = {field: [] for field in config.COLUMN_KEYWORDS}

    for index, header in enumerate(headers):
        clean = header.strip().lower()
        for field, keywords in config.COLUMN_KEYWORDS.items():
            if clean.startswith(keywords):
                found[field].append(index)

    columns = {}
    for field in config.SINGLE_FIELDS:
        matches = found[field]
        if len(matches) != 1:
            raise ValueError(
                f"Expected exactly 1 column for '{field}', found {len(matches)}: "
                f"{[headers[i] for i in matches]}"
            )
        columns[field] = matches[0]

    for field in config.MULTI_FIELDS:
        if not found[field]:
            raise ValueError(f"No column found for '{field}'")
        columns[field] = found[field]

    return columns


def read_rows(start_row=2):
    """Return (columns, records) for sheet rows from start_row to the end."""
    client = gspread.service_account(filename=config.CREDENTIALS_FILE)
    worksheet = client.open_by_key(config.SHEET_ID).get_worksheet_by_id(config.WORKSHEET_GID)

    headers = worksheet.row_values(1)
    columns = find_columns(headers)

    last_col = gspread.utils.rowcol_to_a1(1, len(headers)).rstrip("0123456789")  # e.g. "I"
    rows = worksheet.get(f"A{start_row}:{last_col}")    # only these rows are downloaded

    records = []
    for offset, row in enumerate(rows):
        def cell(i):
            return row[i].strip() if i < len(row) else ""

        company_cell = next((cell(i) for i in columns["companies"] if cell(i)), "")
        records.append({
            "row_number": start_row + offset,
            "timestamp": cell(columns["timestamp"]),
            "email": cell(columns["email"]).lower(),
            "name": cell(columns["name"]),
            "phone": cell(columns["phone"]),
            "qualification": cell(columns["qualification"]),
            "companies_raw": company_cell,
        })
    return columns, records


if __name__ == "__main__":
    columns, records = read_rows()
    print("COLUMNS:", columns)
    for r in records:
        print(r)