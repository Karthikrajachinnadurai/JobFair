import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, qs } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading, Pager, formatTime } from '../../components/ui'

export default function ChangeLog() {
  const [page, setPage] = useState(0)
  const { data, error, loading } = useLoad(() => api('/api/admin/changes' + qs({ page, size: 50 })), [page])
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Change log</h1>
          <p className="muted">Every absent company the help desk replaced, newest first.</p>
        </div>
      </div>
      <ErrorBox error={error} />
      {loading && !data ? <Loading /> : data && (
        <>
          <div className="table-wrap">
            <table>
              <thead><tr><th>When</th><th>Candidate</th><th>Removed (absent)</th><th>Added</th><th>By</th></tr></thead>
              <tbody>
                {data.content.map((c) => (
                  <tr key={c.id}>
                    <td>{formatTime(c.changedAt)}</td>
                    <td><Link to={'/admin/candidates/' + c.studentId}>{c.studentName}</Link><div className="muted small">{c.studentEmail}</div></td>
                    <td>{c.removedCompany}</td>
                    <td>{c.addedCompany}</td>
                    <td>{c.changedBy}</td>
                  </tr>
                ))}
                {data.content.length === 0 && <tr><td colSpan="5" className="muted">No replacements yet.</td></tr>}
              </tbody>
            </table>
          </div>
          <Pager page={data.page} totalPages={data.totalPages} onPage={setPage} />
        </>
      )}
    </>
  )
}
