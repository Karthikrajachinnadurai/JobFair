import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { AbsentBadge, ErrorBox, Loading, Modal, StatusBadge, SuccessBox, formatTime } from '../../components/ui'

/** Pick the new company for one absent company, then confirm. */
function ReplaceDialog({ student, removed, onDone, onClose }) {
  const options = useLoad(() => api('/api/helpdesk/students/' + student.id + '/options'), [student.id])
  const [pick, setPick] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function confirm() {
    setBusy(true)
    setError(null)
    try {
      const updated = await api('/api/helpdesk/students/' + student.id + '/replace', {
        method: 'POST',
        body: { removeCompanyId: removed.companyId, addCompanyId: pick.id },
      })
      onDone(updated, removed.companyName + ' replaced with ' + pick.name + '.')
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  return (
    <Modal title={'Replace ' + removed.companyName} onClose={onClose}>
      <ErrorBox error={error || options.error} />
      <p className="muted" style={{ marginTop: 0 }}>
        Companies that accept <strong>{student.qualification}</strong>, are present, and are not already chosen. Let the candidate pick one.
      </p>
      {options.loading ? <Loading /> : (
        <div className="option-list">
          {(options.data || []).map((c) => (
            <label key={c.id} className={'option' + (pick && pick.id === c.id ? ' selected' : '')}>
              <input type="radio" name="replacement" checked={!!pick && pick.id === c.id} onChange={() => setPick(c)} />
              {c.name}
            </label>
          ))}
          {options.data && options.data.length === 0 && <p className="muted">No other eligible company is available.</p>}
        </div>
      )}
      <div className="form-actions">
        <button className="btn" onClick={onClose}>Cancel</button>
        <button className="btn btn-primary" disabled={!pick || busy} onClick={confirm}>
          {busy ? 'Replacing…' : pick ? 'Replace with ' + pick.name : 'Choose a company'}
        </button>
      </div>
    </Modal>
  )
}

/** Help desk step 2: the candidate's companies; absent ones can be replaced. */
export default function HelpdeskStudent({ base }) {
  const { id } = useParams()
  const student = useLoad(() => api('/api/helpdesk/students/' + id), [id])
  const [replacing, setReplacing] = useState(null)
  const [message, setMessage] = useState(null)
  const s = student.data

  if (student.loading && !s) return <Loading />
  if (student.error && !s) return <ErrorBox error={student.error} />

  const absentCount = s.companies.filter((c) => c.companyAbsent).length

  return (
    <>
      <div className="page-head">
        <div>
          <Link to={base} className="small">← Search again</Link>
          <h1>{s.name}</h1>
          <p className="muted">{s.email} · {s.phone || 'no phone'} · {s.qualification}</p>
        </div>
      </div>
      <SuccessBox message={message} onClose={() => setMessage(null)} />
      {absentCount > 0
        ? <div className="alert alert-warn">{absentCount} of this candidate's companies {absentCount === 1 ? 'is' : 'are'} absent. Use “Replace” to pick another company.</div>
        : <div className="alert alert-success">All of this candidate's companies are present. Nothing to replace.</div>}

      <div className="table-wrap">
        <table>
          <thead><tr><th>Company</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {s.companies.map((c) => (
              <tr key={c.registrationId} className={c.companyAbsent ? 'row-absent' : ''}>
                <td><strong>{c.companyName}</strong> {c.companyAbsent && <AbsentBadge />}</td>
                <td><StatusBadge status={c.status} /></td>
                <td>
                  {c.companyAbsent
                    ? <button className="btn btn-primary btn-sm" onClick={() => setReplacing(c)}>Replace</button>
                    : <span className="muted small">present – cannot be changed</span>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <h2>Earlier replacements</h2>
      {s.changes.length === 0 ? <p className="muted">None.</p> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>When</th><th>Removed</th><th>Added</th><th>By</th></tr></thead>
            <tbody>
              {s.changes.map((c) => (
                <tr key={c.id}><td>{formatTime(c.changedAt)}</td><td>{c.removedCompany}</td><td>{c.addedCompany}</td><td>{c.changedBy}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {replacing && (
        <ReplaceDialog
          student={s}
          removed={replacing}
          onClose={() => setReplacing(null)}
          onDone={(_updated, text) => {
            setReplacing(null)
            setMessage(text)
            student.reload(true)
          }}
        />
      )}
    </>
  )
}
