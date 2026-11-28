import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading } from '../../components/ui'

const MAX = 5

/** Walk-in: the admin registers a candidate and picks 1 to 5 eligible companies. */
export default function NewCandidate() {
  const navigate = useNavigate()
  const courses = useLoad(() => api('/api/admin/courses'), [])
  const companies = useLoad(() => api('/api/admin/companies'), [])
  const [form, setForm] = useState({ name: '', email: '', phone: '', courseId: '' })
  const [chosen, setChosen] = useState([])
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const absentIds = useMemo(() => new Set((companies.data || []).filter((c) => c.absent).map((c) => c.id)), [companies.data])
  const eligible = useMemo(() => {
    const course = (courses.data || []).find((c) => String(c.id) === String(form.courseId))
    if (!course) return []
    return course.companies
      .filter((c) => !absentIds.has(c.id))
      .sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }))
  }, [courses.data, form.courseId, absentIds])

  function set(field, value) {
    setForm({ ...form, [field]: value })
    if (field === 'courseId') setChosen([])
  }

  function toggle(id) {
    if (chosen.includes(id)) setChosen(chosen.filter((x) => x !== id))
    else if (chosen.length < MAX) setChosen([...chosen, id])
  }

  async function submit(e) {
    e.preventDefault()
    if (chosen.length === 0) {
      setError('Choose at least one company')
      return
    }
    setBusy(true)
    setError(null)
    try {
      const created = await api('/api/admin/students', {
        method: 'POST',
        body: { name: form.name.trim(), email: form.email.trim(), phone: form.phone.trim(), courseId: Number(form.courseId), companyIds: chosen },
      })
      navigate('/admin/candidates/' + created.id, { replace: true })
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  if (courses.loading || companies.loading) return <Loading />

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Add walk-in candidate</h1>
          <p className="muted">For candidates who could not use the Google Form. Up to {MAX} companies that accept their qualification.</p>
        </div>
      </div>
      <form className="panel form" onSubmit={submit} style={{ maxWidth: 760 }}>
        <ErrorBox error={error || courses.error || companies.error} />
        <div className="row2">
          <label>Name<input value={form.name} onChange={(e) => set('name', e.target.value)} required maxLength={150} /></label>
          <label>Email<input type="email" value={form.email} onChange={(e) => set('email', e.target.value)} required /></label>
        </div>
        <div className="row2">
          <label>Phone<input value={form.phone} onChange={(e) => set('phone', e.target.value)} maxLength={20} /></label>
          <label>
            Highest qualification
            <select value={form.courseId} onChange={(e) => set('courseId', e.target.value)} required>
              <option value="">Choose…</option>
              {(courses.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </label>
        </div>
        {form.courseId && (
          <div>
            <strong>Companies ({chosen.length} of max {MAX})</strong>
            <div className="checks" style={{ marginTop: 6 }}>
              {eligible.map((c) => (
                <label key={c.id}>
                  <input type="checkbox" checked={chosen.includes(c.id)} onChange={() => toggle(c.id)}
                         disabled={!chosen.includes(c.id) && chosen.length >= MAX} />
                  {c.name}
                </label>
              ))}
              {eligible.length === 0 && <span className="muted">No present company accepts this qualification.</span>}
            </div>
          </div>
        )}
        <div className="form-actions">
          <button type="button" className="btn" onClick={() => navigate(-1)}>Cancel</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Register candidate'}</button>
        </div>
      </form>
    </>
  )
}
