import { useState } from 'react'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading, Modal, SuccessBox } from '../../components/ui'

function NameForm({ initial, onSave, onCancel }) {
  const [name, setName] = useState(initial || '')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await onSave(name.trim())
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }
  return (
    <form className="form" onSubmit={submit}>
      <ErrorBox error={error} />
      <label>
        Name (exactly as the Google Form option)
        <input value={name} onChange={(e) => setName(e.target.value)} required maxLength={50} autoFocus />
      </label>
      <div className="form-actions">
        <button type="button" className="btn" onClick={onCancel}>Cancel</button>
        <button className="btn btn-primary" disabled={busy}>Save</button>
      </div>
    </form>
  )
}

export default function Qualifications() {
  const { data, error, loading, reload } = useLoad(() => api('/api/admin/courses'), [])
  const [editing, setEditing] = useState(null) // null | 'new' | course
  const [err, setErr] = useState(null)
  const [message, setMessage] = useState(null)

  async function save(name) {
    if (editing === 'new') {
      await api('/api/admin/courses', { method: 'POST', body: { name } })
    } else {
      await api('/api/admin/courses/' + editing.id, { method: 'PUT', body: { name } })
    }
    setEditing(null)
    setMessage('Qualification "' + name + '" saved.')
    reload(true)
  }

  async function remove(c) {
    if (!window.confirm('Delete qualification ' + c.name + '?')) return
    setErr(null)
    try {
      await api('/api/admin/courses/' + c.id, { method: 'DELETE' })
      setMessage(c.name + ' deleted.')
      reload(true)
    } catch (e) {
      setErr(e.message)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Qualifications</h1>
          <p className="muted">The "Highest qualification" options of the Google Form. Names must match the form exactly.</p>
        </div>
        <button className="btn btn-primary" onClick={() => setEditing('new')}>Add qualification</button>
      </div>
      <ErrorBox error={err || error} onClose={() => setErr(null)} />
      <SuccessBox message={message} onClose={() => setMessage(null)} />
      {loading && !data ? <Loading /> : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>Qualification</th><th className="num">Candidates</th><th className="num">Companies accepting</th><th></th></tr>
            </thead>
            <tbody>
              {(data || []).map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong></td>
                  <td className="num">{c.students}</td>
                  <td className="num" title={c.companies.map((x) => x.name).join(', ')}>{c.companies.length}</td>
                  <td>
                    <div className="actions">
                      <button className="btn btn-sm" onClick={() => setEditing(c)}>Rename</button>
                      <button className="btn btn-sm btn-danger" onClick={() => remove(c)}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <Modal title={editing === 'new' ? 'Add qualification' : 'Rename ' + editing.name} onClose={() => setEditing(null)}>
          <NameForm initial={editing === 'new' ? '' : editing.name} onSave={save} onCancel={() => setEditing(null)} />
        </Modal>
      )}
    </>
  )
}
