import re
import config


def validate(record, courses, companies, eligible):
    """
    record    : one dict from sheet_reader.read_rows()
    courses   : {"B.Com": 5, "BBA": 6, ...}            name -> course_id
    companies : {"Company 1": 1, "Company 2": 2, ...}  name -> company_id
    eligible  : {(company_id, course_id), ...}         allowed pairs

    Returns (clean, errors). If errors is empty, clean is ready to save.
    """
    errors = []

    # 1. Basic fields
    if not record["email"] or "@" not in record["email"]:
        errors.append("missing or invalid email")
    if not record["name"]:
        errors.append("name is empty")
    if not re.fullmatch(config.PHONE_REGEX, record["phone"]):
        errors.append(f"invalid phone '{record['phone']}'")

    # 2. Qualification must exist exactly
    course_id = courses.get(record["qualification"])
    if course_id is None:
        errors.append(f"unknown qualification '{record['qualification']}'")

    # 3. Split the companies cell
    names = [n.strip() for n in record["companies_raw"].split(config.COMPANY_SEPARATOR) if n.strip()]

    if len(names) != len(set(names)):
        errors.append("same company chosen twice")
    if not (config.MIN_COMPANIES <= len(names) <= config.MAX_COMPANIES):
        errors.append(f"chose {len(names)} companies, must be "
                      f"{config.MIN_COMPANIES}-{config.MAX_COMPANIES}")

    # 4. Each company must exist (and, if switched on, accept this qualification)
    company_ids = []
    for name in names:
        company_id = companies.get(name)
        if company_id is None:
            errors.append(f"unknown company '{name}'")
        elif (config.CHECK_ELIGIBILITY and course_id is not None
              and (company_id, course_id) not in eligible):
            errors.append(f"'{name}' does not accept '{record['qualification']}'")
        else:
            company_ids.append(company_id)

    if errors:
        return None, errors

    clean = {
        "email": record["email"],
        "name": record["name"],
        "phone": record["phone"],
        "course_id": course_id,
        "company_ids": company_ids,
        "company_names": names,   # for the confirmation email
    }
    return clean, []


if __name__ == "__main__":
    # Check-only test with REAL database data (saves nothing)
    import db
    from sheet_reader import read_rows

    with db.connect() as conn:
        courses, companies, eligible = db.load_lookups(conn)

    _, records = read_rows()
    for r in records:
        clean, errors = validate(r, courses, companies, eligible)
        print(f"Row {r['row_number']} ({r['email']}):",
              "VALID" if clean else errors)