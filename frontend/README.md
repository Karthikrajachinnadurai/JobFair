# MegaJobFair frontend

React (Vite) app for the three portals of the MegaJobFair backend. One login page; each role lands on its own portal.

| Login | Portal | Pages |
|---|---|---|
| `ADMIN` | `/admin` | Dashboard, Companies, Qualifications, Candidates (+ walk-in, detail), Help desk, Logins, Change log, Exports |
| `HELPDESK` | `/helpdesk` | Find candidate → replace an absent company |
| `COMPANY` | `/company` | Own candidates, counts, Shortlist / Select / Reject |

## Run

Needs Node.js 18 or newer (`node -v`). Start the backend first (port 8081).

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and log in with:

| Who | Email | Password |
|---|---|---|
| Admin | your `ADMIN_EMAIL` | your `ADMIN_PASSWORD` |
| Help desk | `helpdesk1@jobfair.local` | your `SEED_HELPDESK_PASSWORD` |
| Company N | `companyN@jobfair.local` (e.g. `company12@jobfair.local`) | your `SEED_COMPANY_PASSWORD` |

The backend only accepts requests from http://localhost:5173 (its `FRONTEND_ORIGINS`), so keep that port.
If the backend runs somewhere else, copy `.env.example` to `.env` and change `VITE_API_URL`.

## Test the whole flow

1. **Admin → Candidates**: open "Test Student 1", note their first company.
2. **Admin → Companies**: search that company, **Mark absent**.
3. **Admin → Help desk** (or log in as `helpdesk1`): search `teststudent1`, open them, **Replace** the absent company, pick a new one.
4. **Admin → Change log**: the replacement is listed.
5. Log out, log in as the new company (`companyN@jobfair.local`): Test Student 1 is listed as Pending → **Shortlist** → **Select**. Selected is final.
6. Log in as admin again: **Dashboard** shows the counts per company; **Candidates → Test Student 1** shows the status, and the admin can override it.
7. **Admin → Candidates → Add walk-in candidate**: pick a qualification; only eligible, present companies are offered, maximum 5.

## Layout

```
src/
  api.js            fetch wrapper: base URL, login token, error messages, CSV download
  auth.jsx          login state (saved in the browser), role → home page
  hooks.js          useLoad: load data, reload, auto-refresh
  App.jsx           routes, role guard
  components/       Layout (sidebar), small UI pieces (badges, modal, pager…)
  pages/Login.jsx
  pages/admin/      Arun's portal pages
  pages/helpdesk/   help desk pages (also used inside the admin portal)
  pages/company/    company portal
```

`npm run build` creates a production build in `dist/`.
