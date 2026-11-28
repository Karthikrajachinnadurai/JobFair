# MegaJobFair backend

Spring Boot 4.2 · Java 21 · Maven · PostgreSQL · Flyway · JWT

**The fair in one line:** a candidate fills the Google Form (name, email, phone, highest qualification) and
picks up to 5 companies that accept that qualification. Each company marks its candidates; if a company is
absent, the help desk swaps it for another eligible company.

| Portal | Role |
|---|---|
| Admin | `ADMIN` (can do everything, including the help desk actions) |
| Help desk | `HELPDESK` |
| Company | `COMPANY` (one login per company, sees only its own candidates) |

Candidates do not log in. Karthik's Python sync writes the form answers into `students` and `registrations`.

---

## 1. Run it

1. Create an empty database: `CREATE DATABASE megajobfair_v2;`
2. Open the `backend` folder in IntelliJ (Maven project, JDK 21).
3. Run → Edit Configurations → `MegaJobFairApplication` → Environment variables (one line, your own values):
   ```
   DB_USERNAME=...;DB_PASSWORD=...;JWT_SECRET=...;ADMIN_EMAIL=...;ADMIN_PASSWORD=...;SEED_COMPANY_PASSWORD=...;SEED_HELPDESK_PASSWORD=...
   ```
   | Variable | Required | Meaning |
   |---|---|---|
   | `DB_USERNAME`, `DB_PASSWORD` | yes | PostgreSQL login |
   | `JWT_SECRET` | yes | any text of at least 32 characters |
   | `ADMIN_EMAIL`, `ADMIN_PASSWORD` | first run | creates the first admin |
   | `SEED_COMPANY_PASSWORD`, `SEED_HELPDESK_PASSWORD` | while test data is on | passwords of the test logins |
   | `DB_HOST`, `DB_PORT`, `DB_NAME`, `SERVER_PORT` | no | default `localhost`, `5432`, `megajobfair_v2`, `8081` |
   | `SEED_TEST_DATA`, `SEED_TEST_STUDENTS` | no | default `true`; `SEED_TEST_DATA=false` for the real fair |

   Keep "Store as project file" unticked. No secret is written in any project file; the repository is public.
4. Run `MegaJobFairApplication`.
5. Postman: import `MegaJobFair-v2.postman_collection.json`, fill the collection variables (`adminEmail`,
   `adminPassword`, `companyPassword`, `helpdeskPassword`), then **Run collection** on a fresh database (43 tests).

## 2. Test data

- 17 qualifications, exactly as in the form: `10, 12, B.E/B.Tech, B.sc, B.Com, BBA, BA, BCA, B.Ed, ME, M.Tech, M.Sc, M.Com, MBA, MCA, Phd, ITI`
- "Company 1" … "Company 70". Company *i* accepts qualification number *k* (counting from 0) when `(i + k) % 4 == 0`:
  every qualification has 17 or 18 companies. `GET /api/admin/export?type=eligibility` lists them for the form.
- Logins `company1@jobfair.local` … `company70@jobfair.local` and `helpdesk1@jobfair.local`, `helpdesk2@jobfair.local`
- 20 test candidates with 3 to 5 companies each

## 3. Database (`V1__schema.sql`, 7 tables)

| Table | Columns |
|---|---|
| `courses` | id, name |
| `companies` | id, name, absent |
| `company_courses` | company_id, course_id (eligibility) |
| `users` | id, email, password_hash, role, company_id |
| `students` | id, name, email, phone, course_id, created_at |
| `registrations` | id, student_id, company_id, status (unique student + company) |
| `registration_changes` | id, student_id, removed_company_id, added_company_id, changed_by, changed_at |

Karthik's sync inserts `students` (course by exact qualification name) and `registrations` (company by exact name,
status `PENDING`). Never edit `V1__schema.sql` after it has run; add `V2__...sql`.

## 4. Rules (enforced in the backend)

- A candidate has 1 to 5 companies, only companies that accept their qualification, never the same one twice.
- **Help desk replace:** only an **absent** company can be removed; the new one must be eligible, present and not already
  chosen; remove + add is one transaction; every replace is logged in `registration_changes`.
- **Company statuses:** `PENDING → SHORTLISTED → SELECTED / REJECTED` (`PENDING` may go straight to `SELECTED` / `REJECTED`).
  `SELECTED` and `REJECTED` are final for the company; only the admin can correct them.

## 5. API

All requests except login and health need `Authorization: Bearer <token>`.

**Auth:** `POST /api/auth/login` `{ email, password }` · `GET /api/auth/me` · `GET /api/health`

**Admin (`ADMIN`)**

| Method | Path | Body / notes |
|---|---|---|
| GET | `/api/admin/dashboard` | totals, per company, per qualification |
| GET | `/api/admin/companies?search=&absent=` | |
| GET | `/api/admin/companies/{id}` | |
| POST / PUT | `/api/admin/companies`, `/api/admin/companies/{id}` | `{ name, courseIds: [] }` |
| PATCH | `/api/admin/companies/{id}/absent?value=true\|false` | |
| PUT | `/api/admin/companies/{id}/courses` | `{ courseIds: [] }` |
| DELETE | `/api/admin/companies/{id}` | only without candidates and logins |
| GET / POST | `/api/admin/courses` | `{ name }` |
| PUT / DELETE | `/api/admin/courses/{id}` | |
| GET | `/api/admin/users?role=` | |
| POST | `/api/admin/users` | `{ email, password, role, companyId }` (companyId only for COMPANY) |
| POST | `/api/admin/users/{id}/password` | `{ password }` |
| DELETE | `/api/admin/users/{id}` | |
| GET | `/api/admin/students?search=&courseId=&companyId=&page=0&size=50` | |
| GET | `/api/admin/students/{id}` | companies and changes |
| POST | `/api/admin/students` | walk-in `{ name, email, phone, courseId, companyIds: [1..5] }` |
| PUT | `/api/admin/students/{id}` | `{ name, email, phone, courseId }` |
| POST | `/api/admin/students/{id}/companies` | `{ companyId }` |
| DELETE | `/api/admin/registrations/{id}` | remove a company (one must stay) |
| PATCH | `/api/admin/registrations/{id}/status` | `{ status }` any direction |
| GET | `/api/admin/changes?page=&size=` | help desk log |
| GET | `/api/admin/export?type=registrations\|companies\|eligibility` | CSV |

**Help desk (`HELPDESK`, `ADMIN`)**

| Method | Path | Body / notes |
|---|---|---|
| GET | `/api/helpdesk/students?search=` | at least 2 characters |
| GET | `/api/helpdesk/students/{id}` | companies, absent ones flagged |
| GET | `/api/helpdesk/students/{id}/options` | eligible, present, not chosen |
| POST | `/api/helpdesk/students/{id}/replace` | `{ removeCompanyId, addCompanyId }` |

**Company (`COMPANY`)**

| Method | Path | Body / notes |
|---|---|---|
| GET | `/api/company/me` | company and counts |
| GET | `/api/company/students?status=&search=` | own candidates; `allowedNext` = buttons to show |
| PATCH | `/api/company/registrations/{id}` | `{ status }` |
