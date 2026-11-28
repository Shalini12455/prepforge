import { Component } from 'react'

export const Loading = ({ label = 'Loading' }) => <div className="center-box muted">{label}…</div>

export const Notice = ({ type = 'error', children }) =>
  children ? <div className={`notice ${type}`} role={type === 'error' ? 'alert' : 'status'}>{children}</div> : null

export function Score({ value, label }) {
  const shown = value ?? 0
  return (
    <div className="score" style={{ '--value': shown }}>
      <div>
        <strong>{value ?? '–'}</strong>
        <span>{label}</span>
      </div>
    </div>
  )
}

export const Bar = ({ label, value, max = 100, note }) => (
  <div className="bar-row">
    <div className="bar-head"><span>{label}</span><span className="muted">{note ?? `${value}/${max}`}</span></div>
    <div className="bar"><i style={{ width: `${Math.round((value / max) * 100)}%` }} /></div>
  </div>
)

export const List = ({ title, items }) =>
  items?.length ? (
    <>
      <h4>{title}</h4>
      <ul>{items.map((item, i) => <li key={i}>{String(item)}</li>)}</ul>
    </>
  ) : null

export class ErrorBoundary extends Component {
  state = { failed: false }
  static getDerivedStateFromError() { return { failed: true } }
  render() {
    if (!this.state.failed) return this.props.children
    return (
      <div className="center-box">
        <p>This page failed to load.</p>
        <button className="btn" onClick={() => window.location.reload()}>Reload</button>
      </div>
    )
  }
}
