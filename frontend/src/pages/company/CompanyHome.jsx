import { useEffect, useState } from 'react'
import { api, qs } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading, StatCard, StatusBadge, SuccessBox, formatTime } from '../../components/ui'

const ACTIONS = {
  SHORTLISTED: ['Shortlist', 'btn-warn'],
  SELECTED: ['Select', 'btn-ok'],
  REJECTED: ['Reject', 'btn-danger'],
}

/** Company portal: own candidates, counts, and the status buttons. */
export default function CompanyHome() {
  const [status, setStatus] = useState('')
  const [text, setText] = useState('')
  const [search, setSearch] = useState('')
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)
  const [busyId, setBusyId] = useState(null)

  useEffect(() => {
    const t = setTimeout(() => setSearch(text.trim()), 300)
    return () => clearTimeout(t)
  }, [text])

  const me = useLoad(() => api('/api/company/me'), [], { refreshMs: 30000 })
  const list = useLoad(() => api('/api/company/students' + qs({ status, search })), [status, search], { refreshMs: 30000 })

  async function change(row, next) {
    const final = next === 'SELECTED' || next === 'REJECTED'
    if (final && !window.confirm(ACTIONS[next][0] + ' ' + row.name + '? This is final.')) return
    setBusyId(row.registrationId)
    setError(null)
    try {
      await api('/api/company/registrations/' + row.registrationId, { method: 'PATCH', body: { status: next } })
      setMessage(row.name + ' is now ' + next.toLowerCase() + '.')
      await Promise.all([list.reload(true), me.reload(true)])
    } catch (e) {
      setError(e.message)
    } finally {
      setBusyId(null)
    }
  }

  const c = me.data

  return (
    <>
      <div className="page-head">
        <div>
          <h1>{c ? c.name : 'My candidates'}</h1>
          {c && <p className="muted">Accepts: {c.qualifications.join(', ') || '–'}</p>}
        </div>
        <button className="btn" onClick={() => { list.reload(); me.reload() }}>Refresh</button>
      </div>
      <ErrorBox error={error || me.error || list.error} onClose={() => setError(null)} />
      <SuccessBox message={message} onClose={() => setMessage(null)} />
      {c && c.absent && <div className="alert alert-error">The organisers have marked this company absent.</div>}

      {c && (
        <div className="stats">
          <StatCard label="Registered" value={c.total} tone="blue" onClick={() => setStatus('')} active={status === ''} />
          <StatCard label="Pending" value={c.pending} onClick={() => setStatus('PENDING')} active={status === 'PENDING'} />
          <StatCard label="Shortlisted" value={c.shortlisted} tone="warn" onClick={() => setStatus('SHORTLISTED')} active={status === 'SHORTLISTED'} />
          <StatCard label="Selected" value={c.selected} tone="ok" onClick={() => setStatus('SELECTED')} active={status === 'SELECTED'} />
          <StatCard label="Rejected" value={c.rejected} tone="bad" onClick={() => setStatus('REJECTED')} active={status === 'REJECTED'} />
        </div>
      )}

      <div className="toolbar">
        <input placeholder="Search name or email…" value={text} onChange={(e) => setText(e.target.value)} style={{ minWidth: 260 }} />
        <span className="muted">{list.data ? list.data.length + ' shown' : ''}</span>
      </div>

      {list.loading && !list.data ? <Loading /> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Candidate</th><th>Phone</th><th>Qualification</th><th>Registered</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {(list.data || []).map((r) => (
                <tr key={r.registrationId}>
                  <td><strong>{r.name}</strong><div className="muted small">{r.email}</div></td>
                  <td>{r.phone}</td>
                  <td>{r.qualification}</td>
                  <td className="muted">{formatTime(r.registeredAt)}</td>
                  <td><StatusBadge status={r.status} /></td>
                  <td>
                    <div className="actions">
                      {r.allowedNext.map((next) => (
                        <button key={next} className={'btn btn-sm ' + ACTIONS[next][1]} disabled={busyId === r.registrationId} onClick={() => change(r, next)}>
                          {ACTIONS[next][0]}
                        </button>
                      ))}
                      {r.allowedNext.length === 0 && <span className="muted small">final</span>}
                    </div>
                  </td>
                </tr>
              ))}
              {list.data && list.data.length === 0 && <tr><td colSpan="6" className="muted">No candidates here.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
