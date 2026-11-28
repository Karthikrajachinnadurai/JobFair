import { useMemo, useState } from 'react'
import { api } from '../../api'
import { useLoad } from '../../hooks'
import { AbsentBadge, ErrorBox, Loading, StatCard } from '../../components/ui'

export default function Dashboard() {
  const { data, error, loading, reload } = useLoad(() => api('/api/admin/dashboard'), [], { refreshMs: 30000 })
  const [search, setSearch] = useState('')
  const [sort, setSort] = useState('name')

  const rows = useMemo(() => {
    if (!data) return []
    const text = search.trim().toLowerCase()
    const list = data.perCompany.filter((c) => !text || c.name.toLowerCase().includes(text))
    const byNumber = (a, b) => a.name.localeCompare(b.name, undefined, { numeric: true })
    if (sort === 'total') return [...list].sort((a, b) => b.total - a.total || byNumber(a, b))
    if (sort === 'selected') return [...list].sort((a, b) => b.selected - a.selected || byNumber(a, b))
    return [...list].sort(byNumber)
  }, [data, search, sort])

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Dashboard</h1>
          <p className="muted">Live counts, refreshed every 30 seconds.</p>
        </div>
        <button className="btn" onClick={() => reload()}>Refresh</button>
      </div>
      <ErrorBox error={error} />
      {loading && !data ? <Loading /> : data && (
        <>
          <div className="stats">
            <StatCard label="Candidates" value={data.students} tone="blue" />
            <StatCard label="Registrations" value={data.registrations} />
            <StatCard label="Companies" value={data.companies} />
            <StatCard label="Absent companies" value={data.absentCompanies} tone={data.absentCompanies ? 'bad' : undefined} />
            <StatCard label="Pending" value={data.pending} />
            <StatCard label="Shortlisted" value={data.shortlisted} tone="warn" />
            <StatCard label="Selected" value={data.selected} tone="ok" />
            <StatCard label="Rejected" value={data.rejected} tone="bad" />
          </div>

          <h2>Registrations per company</h2>
          <div className="toolbar">
            <input placeholder="Search company…" value={search} onChange={(e) => setSearch(e.target.value)} />
            <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort">
              <option value="name">Sort by name</option>
              <option value="total">Most registrations</option>
              <option value="selected">Most selected</option>
            </select>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Company</th>
                  <th className="num">Registered</th>
                  <th className="num">Pending</th>
                  <th className="num">Shortlisted</th>
                  <th className="num">Selected</th>
                  <th className="num">Rejected</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((c) => (
                  <tr key={c.companyId} className={c.absent ? 'row-absent' : ''}>
                    <td>{c.name} {c.absent && <AbsentBadge />}</td>
                    <td className="num"><strong>{c.total}</strong></td>
                    <td className="num">{c.pending}</td>
                    <td className="num">{c.shortlisted}</td>
                    <td className="num">{c.selected}</td>
                    <td className="num">{c.rejected}</td>
                  </tr>
                ))}
                {rows.length === 0 && <tr><td colSpan="6" className="muted">No companies match.</td></tr>}
              </tbody>
            </table>
          </div>

          <h2>Candidates per qualification</h2>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Qualification</th><th className="num">Candidates</th></tr></thead>
              <tbody>
                {data.perQualification.map((q) => (
                  <tr key={q.id}><td>{q.name}</td><td className="num">{q.count}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </>
  )
}
