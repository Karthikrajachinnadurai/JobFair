import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { AbsentBadge, ErrorBox, Loading, Modal, StatusBadge, SuccessBox, formatTime, statusLabel } from '../../components/ui'

const STATUSES = ['PENDING', 'SHORTLISTED', 'SELECTED', 'REJECTED']
const MAX = 5

function EditForm({ student, courses, onSaved, onCancel }) {
  const [form, setForm] = useState({ name: student.name, email: student.email, phone: student.phone || '', courseId: student.courseId })
  const [error, setError] = useState(null)
  async function submit(e) {
    e.preventDefault()
    setError(null)
    try {
      const saved = await api('/api/admin/students/' + student.id, {
        method: 'PUT',
        body: { ...form, courseId: Number(form.courseId) },
      })
      onSaved(saved)
    } catch (err) {
      setError(err.message)
    }
  }
  return (
    <form className="form" onSubmit={submit}>
      <ErrorBox error={error} />
      <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
      <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></label>
      <label>Phone<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></label>
      <label>
        Highest qualification
        <select value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })}>
          {courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </label>
      <p className="muted small">Changing the qualification does not remove companies already chosen.</p>
      <div className="form-actions">
        <button type="button" className="btn" onClick={onCancel}>Cancel</button>
        <button className="btn btn-primary">Save</button>
      </div>
    </form>
  )
}

export default function CandidateDetail() {
  const { id } = useParams()
  const student = useLoad(() => api('/api/admin/students/' + id), [id])
  const options = useLoad(() => api('/api/helpdesk/students/' + id + '/options'), [id])
  const courses = useLoad(() => api('/api/admin/courses'), [])
  const [editing, setEditing] = useState(false)
  const [addId, setAddId] = useState('')
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)

  const s = student.data

  async function run(action, success) {
    setError(null)
    setMessage(null)
    try {
      await action()
      setMessage(success)
      await student.reload(true)
      await options.reload(true)
    } catch (e) {
      setError(e.message)
    }
  }

  function setStatus(r, status) {
    if (status === r.status) return
    run(() => api('/api/admin/registrations/' + r.registrationId + '/status', { method: 'PATCH', body: { status } }),
      r.companyName + ': status set to ' + statusLabel(status) + '.')
  }

  function removeCompany(r) {
    if (!window.confirm('Remove ' + r.companyName + ' from ' + s.name + '?')) return
    run(() => api('/api/admin/registrations/' + r.registrationId, { method: 'DELETE' }), r.companyName + ' removed.')
  }

  function addCompany() {
    if (!addId) return
    run(() => api('/api/admin/students/' + id + '/companies', { method: 'POST', body: { companyId: Number(addId) } }),
      'Company added.').then(() => setAddId(''))
  }

  if (student.loading && !s) return <Loading />
  if (student.error && !s) return <ErrorBox error={student.error} />

  return (
    <>
      <div className="page-head">
        <div>
          <Link to="/admin/candidates" className="small">← Candidates</Link>
          <h1>{s.name}</h1>
          <p className="muted">{s.email}</p>
        </div>
        <button className="btn" onClick={() => setEditing(true)} disabled={!courses.data}>Edit details</button>
      </div>
      <ErrorBox error={error} onClose={() => setError(null)} />
      <SuccessBox message={message} onClose={() => setMessage(null)} />

      <div className="panel info-grid">
        <div><div className="k">Phone</div><div className="v">{s.phone || '–'}</div></div>
        <div><div className="k">Qualification</div><div className="v">{s.qualification}</div></div>
        <div><div className="k">Registered</div><div className="v">{formatTime(s.registeredAt)}</div></div>
        <div><div className="k">Companies</div><div className="v">{s.companies.length} of {MAX}</div></div>
      </div>

      <h2>Companies</h2>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Company</th><th>Status</th><th>Change status (admin override)</th><th></th></tr></thead>
          <tbody>
            {s.companies.map((r) => (
              <tr key={r.registrationId} className={r.companyAbsent ? 'row-absent' : ''}>
                <td>{r.companyName} {r.companyAbsent && <AbsentBadge />}</td>
                <td><StatusBadge status={r.status} /></td>
                <td>
                  <select value={r.status} onChange={(e) => setStatus(r, e.target.value)} aria-label={'Status for ' + r.companyName}>
                    {STATUSES.map((st) => <option key={st} value={st}>{statusLabel(st)}</option>)}
                  </select>
                </td>
                <td>
                  <button className="btn btn-sm btn-danger" onClick={() => removeCompany(r)} disabled={s.companies.length <= 1}>Remove</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="toolbar" style={{ marginTop: 12 }}>
        <select value={addId} onChange={(e) => setAddId(e.target.value)} disabled={s.companies.length >= MAX} aria-label="Company to add">
          <option value="">{s.companies.length >= MAX ? 'Already has ' + MAX + ' companies' : 'Add an eligible company…'}</option>
          {(options.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <button className="btn btn-primary" onClick={addCompany} disabled={!addId || s.companies.length >= MAX}>Add company</button>
      </div>

      <h2>Help desk changes</h2>
      {s.changes.length === 0 ? <p className="muted">No replacements for this candidate.</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>When</th><th>Removed (absent)</th><th>Added</th><th>By</th></tr></thead>
            <tbody>
              {s.changes.map((c) => (
                <tr key={c.id}>
                  <td>{formatTime(c.changedAt)}</td><td>{c.removedCompany}</td><td>{c.addedCompany}</td><td>{c.changedBy}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {editing && courses.data && (
        <Modal title={'Edit ' + s.name} onClose={() => setEditing(false)}>
          <EditForm
            student={s}
            courses={courses.data}
            onCancel={() => setEditing(false)}
            onSaved={() => {
              setEditing(false)
              setMessage('Details saved.')
              student.reload(true)
              options.reload(true)
            }}
          />
        </Modal>
      )}
    </>
  )
}
