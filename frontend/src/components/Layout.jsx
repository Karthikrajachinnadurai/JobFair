import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'
import Icon from './Icon'

// [path, label, exact match, icon]
const MENUS = {
  ADMIN: [
    ['/admin', 'Dashboard', true, 'dashboard'],
    ['/admin/companies', 'Companies', false, 'building'],
    ['/admin/qualifications', 'Qualifications', false, 'cap'],
    ['/admin/candidates', 'Candidates', false, 'users'],
    ['/admin/helpdesk', 'Help desk', false, 'lifebuoy'],
    ['/admin/logins', 'Logins', false, 'key'],
    ['/admin/changes', 'Change log', false, 'history'],
    ['/admin/exports', 'Exports', false, 'download'],
  ],
  HELPDESK: [['/helpdesk', 'Find candidate', true, 'search']],
  COMPANY: [['/company', 'My candidates', true, 'users']],
}

const ROLE_TITLE = { ADMIN: 'Admin', HELPDESK: 'Help desk', COMPANY: 'Company' }

export default function Layout() {
  const { auth, logout } = useAuth()
  const navigate = useNavigate()
  const menu = MENUS[auth.role] || []
  const initial = (auth.email || '?').trim().charAt(0).toUpperCase()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          MegaJobFair
          <span className="brand-sub">{ROLE_TITLE[auth.role]}{auth.companyName ? ' · ' + auth.companyName : ''}</span>
        </div>

        <nav aria-label="Main menu">
          {menu.map(([to, label, end, icon]) => (
            <NavLink key={to} to={to} end={!!end} className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
              <Icon name={icon} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-foot">
          <div className="user-card">
            <div className="avatar" aria-hidden="true">{initial}</div>
            <div className="user-text">
              <div className="user-email" title={auth.email}>{auth.email}</div>
              <div className="user-role">{auth.companyName || ROLE_TITLE[auth.role]}</div>
            </div>
          </div>
          <button className="btn btn-logout" onClick={handleLogout}>
            <Icon name="logout" size={17} />
            <span>Log out</span>
          </button>
        </div>
      </aside>

      <main className="content">
        <Outlet />
      </main>
    </div>
  )
}
