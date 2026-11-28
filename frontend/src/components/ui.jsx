import { useEffect } from 'react'

export function ErrorBox({ error, onClose }) {
  if (!error) return null
  return (
    <div className="alert alert-error" role="alert">
      <span>{error}</span>
      {onClose && <button className="link" onClick={onClose}>Dismiss</button>}
    </div>
  )
}

export function SuccessBox({ message, onClose }) {
  if (!message) return null
  return (
    <div className="alert alert-success" role="status">
      <span>{message}</span>
      {onClose && <button className="link" onClick={onClose}>Dismiss</button>}
    </div>
  )
}

export function Loading({ text = 'Loading…' }) {
  return (
    <div className="loading muted" role="status">
      <span className="spinner" aria-hidden="true" />
      {text}
    </div>
  )
}

export function Modal({ title, onClose, children, width = 520 }) {
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])
  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <div className="modal" style={{ maxWidth: width }} onMouseDown={(e) => e.stopPropagation()} role="dialog" aria-label={title}>
        <div className="modal-head">
          <h3>{title}</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Close">×</button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  )
}

const STATUS_LABEL = { PENDING: 'Pending', SHORTLISTED: 'Shortlisted', SELECTED: 'Selected', REJECTED: 'Rejected' }

export function statusLabel(s) {
  return STATUS_LABEL[s] || s
}

export function StatusBadge({ status }) {
  return <span className={'badge badge-' + String(status).toLowerCase()}>{statusLabel(status)}</span>
}

export function AbsentBadge() {
  return <span className="badge badge-absent">Absent</span>
}

export function StatCard({ label, value, tone, onClick, active }) {
  const Tag = onClick ? 'button' : 'div'
  return (
    <Tag className={'stat' + (tone ? ' stat-' + tone : '') + (active ? ' stat-active' : '')} onClick={onClick}>
      <div className="stat-value">{value ?? '–'}</div>
      <div className="stat-label">{label}</div>
    </Tag>
  )
}

export function Pager({ page, totalPages, onPage }) {
  if (!totalPages || totalPages <= 1) return null
  return (
    <div className="pager">
      <button className="btn" disabled={page <= 0} onClick={() => onPage(page - 1)}>Previous</button>
      <span className="muted">Page {page + 1} of {totalPages}</span>
      <button className="btn" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>Next</button>
    </div>
  )
}

export function formatTime(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return d.toLocaleString(undefined, { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
}
