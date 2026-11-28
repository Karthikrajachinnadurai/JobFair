import { useState } from 'react'
import { download } from '../../api'
import { ErrorBox } from '../../components/ui'

const EXPORTS = [
  ['registrations', 'Registrations', 'One row per candidate per company: name, email, phone, qualification, company, status.'],
  ['companies', 'Companies', 'One row per company: absent or not, accepted qualifications, and counts per status.'],
  ['eligibility', 'Eligibility', 'For each qualification, the exact company names that accept it. Use this to build the Google Form sections.'],
]

export default function Exports() {
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(null)

  async function get(type) {
    setBusy(type)
    setError(null)
    try {
      await download('/api/admin/export?type=' + type, 'megajobfair-' + type + '.csv')
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(null)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Exports</h1>
          <p className="muted">CSV files that open in Excel.</p>
        </div>
      </div>
      <ErrorBox error={error} onClose={() => setError(null)} />
      {EXPORTS.map(([type, title, text]) => (
        <div key={type} className="panel" style={{ display: 'flex', justifyContent: 'space-between', gap: 16, alignItems: 'center' }}>
          <div>
            <h3>{title}</h3>
            <p className="muted" style={{ margin: '4px 0 0' }}>{text}</p>
          </div>
          <button className="btn btn-primary" onClick={() => get(type)} disabled={busy === type}>
            {busy === type ? 'Preparing…' : 'Download CSV'}
          </button>
        </div>
      ))}
    </>
  )
}
