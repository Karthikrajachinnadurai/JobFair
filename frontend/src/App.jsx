import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, homeFor, useAuth } from './auth'
import Layout from './components/Layout'
import Login from './pages/Login'
import Dashboard from './pages/admin/Dashboard'
import Companies from './pages/admin/Companies'
import Qualifications from './pages/admin/Qualifications'
import Candidates from './pages/admin/Candidates'
import NewCandidate from './pages/admin/NewCandidate'
import CandidateDetail from './pages/admin/CandidateDetail'
import Logins from './pages/admin/Logins'
import ChangeLog from './pages/admin/ChangeLog'
import Exports from './pages/admin/Exports'
import HelpdeskSearch from './pages/helpdesk/HelpdeskSearch'
import HelpdeskStudent from './pages/helpdesk/HelpdeskStudent'
import CompanyHome from './pages/company/CompanyHome'

/** Only lets the given roles in; everyone else goes to their own home page or the login. */
function RequireRole({ roles, children }) {
  const { auth } = useAuth()
  if (!auth) return <Navigate to="/login" replace />
  if (!roles.includes(auth.role)) return <Navigate to={homeFor(auth.role)} replace />
  return children
}

function Home() {
  const { auth } = useAuth()
  return <Navigate to={auth ? homeFor(auth.role) : '/login'} replace />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />

          <Route path="/admin" element={<RequireRole roles={['ADMIN']}><Layout /></RequireRole>}>
            <Route index element={<Dashboard />} />
            <Route path="companies" element={<Companies />} />
            <Route path="qualifications" element={<Qualifications />} />
            <Route path="candidates" element={<Candidates />} />
            <Route path="candidates/new" element={<NewCandidate />} />
            <Route path="candidates/:id" element={<CandidateDetail />} />
            <Route path="helpdesk" element={<HelpdeskSearch base="/admin/helpdesk" />} />
            <Route path="helpdesk/:id" element={<HelpdeskStudent base="/admin/helpdesk" />} />
            <Route path="logins" element={<Logins />} />
            <Route path="changes" element={<ChangeLog />} />
            <Route path="exports" element={<Exports />} />
          </Route>

          <Route path="/helpdesk" element={<RequireRole roles={['HELPDESK']}><Layout /></RequireRole>}>
            <Route index element={<HelpdeskSearch base="/helpdesk" />} />
            <Route path=":id" element={<HelpdeskStudent base="/helpdesk" />} />
          </Route>

          <Route path="/company" element={<RequireRole roles={['COMPANY']}><Layout /></RequireRole>}>
            <Route index element={<CompanyHome />} />
          </Route>

          <Route path="*" element={<Home />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
