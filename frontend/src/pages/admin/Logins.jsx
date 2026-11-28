import { useState } from 'react'
import { api, qs } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading, Modal, SuccessBox } from '../../components/ui'

const ROLES = [['', 'All'], ['ADMIN', 'Admins'], ['HELPDESK', 'Help desk'], ['COMPANY', 'Companies']]

function CreateForm({ companies, onSaved, onCancel }) {
  const [form, setForm] = useState({ role: 'HELPDESK', email: '', password: '', companyId: '' })
  const [error, setError] = useState(null)
  async function submit(e) {
    e.preventDefault()
    setError(null)
    try {
      const body = {
        email: form.email.trim(),
        password: form.password,
        role: form.role,
        companyId: form.role === 'COMPANY' ? Number(form.companyId) : null,
      }
      onSaved(await api('/api/admin/users', { method: 'POST', body }))
    } catch (err) {
      setError(err.message)
    }
  }
  return (
    <form className="form" onSubmit={submit}>
      <ErrorBox error={error} />
      <label>
        Role
        <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>
          <option value="HELPDESK">Help desk volunteer</option>
          <option value="COMPANY">Company</option>
          <option value="ADMIN">Admin</option>
        </select>
      </label>
      {form.role === 'COMPANY' && (
        <label>
          Company
          <select value={form.companyId} onChange={(e) => setForm({ ...form, companyId: e.target.value })} required>
            <option value="">Choose…</option>
            {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>
      )}
      <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></label>
      <label>Password (at least 8 characters)<input type="password" value={form.password} minLength={8} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></label>
      <div className="form-actions">
        <button type="button" className="btn" onClick={onCancel}>Cancel</button>
        <button className="btn btn-primary">Create login</button>
      </div>
    </form>
  )
}

function PasswordForm({ user, onSaved, onCancel }) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  async function submit(e) {
    e.preventDefault()
    setError(null)
    try {
      await api('/api/admin/users/' + user.id + '/password', { method: 'POST', body: { password } })
      onSaved()
    } catch (err) {
      setError(err.message)
    }
  }
  return (
    <form className="form" onSubmit={submit}>
      <ErrorBox error={error} />
      <label>New password (at least 8 characters)<input type="password" value={password} minLength={8} onChange={(e) => setPassword(e.target.value)} required autoFocus /></label>
      <div className="form-actions">
        <button type="button" className="btn" onClick={onCancel}>Cancel</button>
        <button className="btn btn-primary">Save password</button>
      </div>
    </form>
  )
}

export default function Logins() {
  const [role, setRole] = useState('')
  const users = useLoad(() => api('/api/admin/users' + qs({ role })), [role])
  const companies = useLoad(() => api('/api/admin/companies'), [])
  const [creating, setCreating] = useState(false)
  const [pwFor, setPwFor] = useState(null)
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)
  const sortedCompanies = (companies.data || []).slice().sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }))

  async function remove(u) {
    if (!window.confirm('Delete the login ' + u.email + '?')) return
    setError(null)
    try {
      await api('/api/admin/users/' + u.id, { method: 'DELETE' })
      setMessage(u.email + ' deleted.')
      users.reload(true)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Logins</h1>
          <p className="muted">Admins, help desk volunteers and one login per company.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setCreating(true)} disabled={!companies.data}>Create login</button>
      </div>
      <ErrorBox error={error || users.error} onClose={() => setError(null)} />
      <SuccessBox message={message} onClose={() => setMessage(null)} />
      <div className="toolbar">
        {ROLES.map(([value, label]) => (
          <button key={value} className={'btn btn-sm' + (role === value ? ' btn-primary' : '')} onClick={() => setRole(value)}>{label}</button>
        ))}
      </div>
      {users.loading && !users.data ? <Loading /> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Email</th><th>Role</th><th>Company</th><th></th></tr></thead>
            <tbody>
              {(users.data || []).map((u) => (
                <tr key={u.id}>
                  <td>{u.email}</td>
                  <td><span className="badge badge-role">{u.role}</span></td>
                  <td>{u.companyName || <span className="muted">–</span>}</td>
                  <td>
                    <div className="actions">
                      <button className="btn btn-sm" onClick={() => setPwFor(u)}>Reset password</button>
                      <button className="btn btn-sm btn-danger" onClick={() => remove(u)}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {creating && (
        <Modal title="Create login" onClose={() => setCreating(false)}>
          <CreateForm
            companies={sortedCompanies}
            onCancel={() => setCreating(false)}
            onSaved={(u) => {
              setCreating(false)
              setMessage('Login ' + u.email + ' created.')
              users.reload(true)
            }}
          />
        </Modal>
      )}
      {pwFor && (
        <Modal title={'Reset password: ' + pwFor.email} onClose={() => setPwFor(null)}>
          <PasswordForm
            user={pwFor}
            onCancel={() => setPwFor(null)}
            onSaved={() => {
              setMessage('Password changed for ' + pwFor.email + '.')
              setPwFor(null)
            }}
          />
        </Modal>
      )}
    </>
  )
}
