import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'

const MENUS = {
  ADMIN: [
    ['/admin', 'Dashboard', true],
    ['/admin/companies', 'Companies'],
    ['/admin/qualifications', 'Qualifications'],
    ['/admin/candidates', 'Candidates'],
    ['/admin/helpdesk', 'Help desk'],
    ['/admin/logins', 'Logins'],
    ['/admin/changes', 'Change log'],
    ['/admin/exports', 'Exports'],
  ],
  HELPDESK: [['/helpdesk', 'Find candidate', true]],
  COMPANY: [['/company', 'My candidates', true]],
}

const ROLE_TITLE = { ADMIN: 'Admin', HELPDESK: 'Help desk', COMPANY: 'Company' }

export default function Layout() {
  const { auth, logout } = useAuth()
  const navigate = useNavigate()
  const menu = MENUS[auth.role] || []

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          MegaJobFair
          <span className="brand-sub">{ROLE_TITLE[auth.role]}{auth.companyName ? ' · ' + auth.companyName : ''}</span>
        </div>
        <nav>
          {menu.map(([to, label, end]) => (
            <NavLink key={to} to={to} end={!!end} className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="muted small">{auth.email}</div>
          <button
            className="btn btn-ghost"
            onClick={() => {
              logout()
              navigate('/login')
            }}
          >
            Log out
          </button>
        </div>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
