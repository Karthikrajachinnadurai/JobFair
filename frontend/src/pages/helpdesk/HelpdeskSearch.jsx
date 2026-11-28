import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, qs } from '../../api'
import { AbsentBadge, ErrorBox } from '../../components/ui'

/** Help desk step 1: find the candidate standing at the desk. */
export default function HelpdeskSearch({ base }) {
  const navigate = useNavigate()
  const [text, setText] = useState('')
  const [results, setResults] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    const q = text.trim()
    if (q.length < 2) {
      setResults(null)
      return undefined
    }
    const t = setTimeout(async () => {
      try {
        setResults(await api('/api/helpdesk/students' + qs({ search: q })))
        setError(null)
      } catch (e) {
        setError(e.message)
      }
    }, 300)
    return () => clearTimeout(t)
  }, [text])

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Help desk</h1>
          <p className="muted">Find the candidate, then replace any company that is marked absent.</p>
        </div>
      </div>
      <ErrorBox error={error} />
      <div className="toolbar">
        <input
          placeholder="Type the candidate's name, email or phone…"
          value={text}
          onChange={(e) => setText(e.target.value)}
          style={{ minWidth: 340, fontSize: 16 }}
          autoFocus
        />
      </div>
      {results && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Qualification</th><th className="num">Companies</th><th></th></tr></thead>
            <tbody>
              {results.map((s) => (
                <tr key={s.id} className={'clickable' + (s.hasAbsentCompany ? ' row-absent' : '')} onClick={() => navigate(base + '/' + s.id)}>
                  <td><strong>{s.name}</strong></td>
                  <td>{s.email}</td>
                  <td>{s.phone}</td>
                  <td>{s.qualification}</td>
                  <td className="num">{s.companies}</td>
                  <td>{s.hasAbsentCompany && <span className="actions"><AbsentBadge /> <span className="small">needs replacement</span></span>}</td>
                </tr>
              ))}
              {results.length === 0 && <tr><td colSpan="6" className="muted">No candidate found.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
      {!results && <p className="muted">Type at least 2 characters.</p>}
    </>
  )
}
