import { useMemo, useState } from 'react'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { AbsentBadge, ErrorBox, Loading, Modal, SuccessBox } from '../../components/ui'

function CompanyForm({ company, courses, onSaved, onCancel }) {
  const [name, setName] = useState(company?.name || '')
  const [courseIds, setCourseIds] = useState(new Set((company?.courses || []).map((c) => c.id)))
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  function toggle(id) {
    const next = new Set(courseIds)
    next.has(id) ? next.delete(id) : next.add(id)
    setCourseIds(next)
  }

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const body = { name: name.trim(), courseIds: [...courseIds] }
      const saved = company
        ? await api('/api/admin/companies/' + company.id, { method: 'PUT', body })
        : await api('/api/admin/companies', { method: 'POST', body })
      onSaved(saved)
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="form" onSubmit={submit}>
      <ErrorBox error={error} />
      <label>
        Company name (exactly as in the Google Form)
        <input value={name} onChange={(e) => setName(e.target.value)} required maxLength={150} autoFocus />
      </label>
      <div>
        <div className="toolbar" style={{ justifyContent: 'space-between', marginBottom: 6 }}>
          <strong>Accepted qualifications ({courseIds.size})</strong>
          <span className="actions">
            <button type="button" className="link" onClick={() => setCourseIds(new Set(courses.map((c) => c.id)))}>All</button>
            <button type="button" className="link" onClick={() => setCourseIds(new Set())}>None</button>
          </span>
        </div>
        <div className="checks">
          {courses.map((c) => (
            <label key={c.id}>
              <input type="checkbox" checked={courseIds.has(c.id)} onChange={() => toggle(c.id)} />
              {c.name}
            </label>
          ))}
        </div>
      </div>
      <div className="form-actions">
        <button type="button" className="btn" onClick={onCancel}>Cancel</button>
        <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
      </div>
    </form>
  )
}

export default function Companies() {
  const companies = useLoad(() => api('/api/admin/companies'), [])
  const courses = useLoad(() => api('/api/admin/courses'), [])
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState('all')
  const [editing, setEditing] = useState(null) // null | 'new' | company
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)

  const rows = useMemo(() => {
    const text = search.trim().toLowerCase()
    return (companies.data || [])
      .filter((c) => !text || c.name.toLowerCase().includes(text))
      .filter((c) => filter === 'all' || (filter === 'absent' ? c.absent : !c.absent))
      .sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }))
  }, [companies.data, search, filter])

  async function setAbsent(c, value) {
    const verb = value ? 'Mark ' + c.name + ' as ABSENT? Candidates who chose it can then be moved by the help desk.' : 'Mark ' + c.name + ' as present?'
    if (!window.confirm(verb)) return
    setError(null)
    try {
      await api('/api/admin/companies/' + c.id + '/absent?value=' + value, { method: 'PATCH' })
      setMessage(c.name + (value ? ' marked absent.' : ' marked present.'))
      companies.reload(true)
    } catch (e) {
      setError(e.message)
    }
  }

  async function remove(c) {
    if (!window.confirm('Delete ' + c.name + '? Only possible when nobody chose it and it has no logins.')) return
    setError(null)
    try {
      await api('/api/admin/companies/' + c.id, { method: 'DELETE' })
      setMessage(c.name + ' deleted.')
      companies.reload(true)
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Companies</h1>
          <p className="muted">Companies start absent; mark a company present when it arrives on job fair day. Absent companies can be replaced by the help desk.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setEditing('new')} disabled={!courses.data}>Add company</button>
      </div>
      <ErrorBox error={error || companies.error || courses.error} onClose={() => setError(null)} />
      <SuccessBox message={message} onClose={() => setMessage(null)} />

      <div className="toolbar">
        <input placeholder="Search company…" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Filter">
          <option value="all">All companies</option>
          <option value="present">Present</option>
          <option value="absent">Absent</option>
        </select>
        <span className="muted">{rows.length} shown</span>
      </div>

      {companies.loading && !companies.data ? <Loading /> : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Company</th>
                <th>Accepted qualifications</th>
                <th className="num">Candidates</th>
                <th>Logins</th>
                <th>Status</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {rows.map((c) => (
                <tr key={c.id} className={c.absent ? 'row-absent' : ''}>
                  <td><strong>{c.name}</strong></td>
                  <td>
                    <div className="chips">
                      {c.courses.map((q) => <span key={q.id} className="chip">{q.name}</span>)}
                      {c.courses.length === 0 && <span className="muted small">none</span>}
                    </div>
                  </td>
                  <td className="num">{c.students}</td>
                  <td className="small">{c.logins.join(', ') || <span className="muted">none</span>}</td>
                  <td>{c.absent ? <AbsentBadge /> : <span className="badge badge-present">Present</span>}</td>
                  <td>
                    <div className="actions">
                      {c.absent
                        ? <button className="btn btn-sm" onClick={() => setAbsent(c, false)}>Mark present</button>
                        : <button className="btn btn-sm btn-danger" onClick={() => setAbsent(c, true)}>Mark absent</button>}
                      <button className="btn btn-sm" onClick={() => setEditing(c)}>Edit</button>
                      <button className="btn btn-sm btn-danger" onClick={() => remove(c)}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
              {rows.length === 0 && <tr><td colSpan="6" className="muted">No companies.</td></tr>}
            </tbody>
          </table>
        </div>
      )}

      {editing && courses.data && (
        <Modal title={editing === 'new' ? 'Add company' : 'Edit ' + editing.name} onClose={() => setEditing(null)} width={640}>
          <CompanyForm
            company={editing === 'new' ? null : editing}
            courses={courses.data}
            onCancel={() => setEditing(null)}
            onSaved={(saved) => {
              setEditing(null)
              setMessage(saved.name + ' saved.')
              companies.reload(true)
            }}
          />
        </Modal>
      )}
    </>
  )
}
