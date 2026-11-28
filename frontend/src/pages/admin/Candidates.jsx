import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, qs } from '../../api'
import { useLoad } from '../../hooks'
import { ErrorBox, Loading, Pager, formatTime } from '../../components/ui'

export default function Candidates() {
  const navigate = useNavigate()
  const [text, setText] = useState('')
  const [search, setSearch] = useState('')
  const [courseId, setCourseId] = useState('')
  const [companyId, setCompanyId] = useState('')
  const [page, setPage] = useState(0)

  // wait until the user stops typing for 300 ms
  useEffect(() => {
    const t = setTimeout(() => {
      setSearch(text.trim())
      setPage(0)
    }, 300)
    return () => clearTimeout(t)
  }, [text])

  const courses = useLoad(() => api('/api/admin/courses'), [])
  const companies = useLoad(() => api('/api/admin/companies'), [])
  const list = useLoad(
    () => api('/api/admin/students' + qs({ search, courseId, companyId, page, size: 50 })),
    [search, courseId, companyId, page],
  )
  const sortedCompanies = (companies.data || []).slice().sort((a, b) => a.name.localeCompare(b.name, undefined, { numeric: true }))

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Candidates</h1>
          <p className="muted">{list.data ? list.data.totalElements + ' candidates found' : ' '}</p>
        </div>
        <Link className="btn btn-primary" to="/admin/candidates/new">Add walk-in candidate</Link>
      </div>
      <ErrorBox error={list.error} />
      <div className="toolbar">
        <input placeholder="Search name, email or phone…" value={text} onChange={(e) => setText(e.target.value)} style={{ minWidth: 260 }} />
        <select value={courseId} onChange={(e) => { setCourseId(e.target.value); setPage(0) }} aria-label="Qualification">
          <option value="">All qualifications</option>
          {(courses.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <select value={companyId} onChange={(e) => { setCompanyId(e.target.value); setPage(0) }} aria-label="Company">
          <option value="">All companies</option>
          {sortedCompanies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>
      {list.loading && !list.data ? <Loading /> : list.data && (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Name</th><th>Email</th><th>Phone</th><th>Qualification</th><th>Registered</th></tr>
              </thead>
              <tbody>
                {list.data.content.map((s) => (
                  <tr key={s.id} className="clickable" onClick={() => navigate('/admin/candidates/' + s.id)}>
                    <td><strong>{s.name}</strong></td>
                    <td>{s.email}</td>
                    <td>{s.phone}</td>
                    <td>{s.qualification}</td>
                    <td className="muted">{formatTime(s.registeredAt)}</td>
                  </tr>
                ))}
                {list.data.content.length === 0 && <tr><td colSpan="5" className="muted">No candidates match.</td></tr>}
              </tbody>
            </table>
          </div>
          <Pager page={list.data.page} totalPages={list.data.totalPages} onPage={setPage} />
        </>
      )}
    </>
  )
}
