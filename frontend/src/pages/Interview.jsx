import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import { useApi } from '../hooks.js'
import { Notice } from '../components/Ui.jsx'

export const CATEGORIES = {
  behavioral: 'Behavioral / HR',
  'dsa-concepts': 'DSA concepts',
  'java-spring': 'Java and Spring Boot',
  react: 'React',
  'databases-oop': 'Databases and OOP',
  'system-design': 'System design',
}

export default function Interview() {
  const navigate = useNavigate()
  const history = useApi('/api/interviews')
  const [form, setForm] = useState({ role: 'Software Engineer', category: 'behavioral', questionCount: 3 })
  const [mode, setMode] = useState('voice')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function start(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const session = await api('/api/interviews', { method: 'POST', body: { ...form, questionCount: Number(form.questionCount) } })
      navigate(`/interview/${session.id}?mode=${mode}`)
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value })

  return (
    <>
      <h1>AI mock interview</h1>
      <div className="grid two">
        <form className="card" onSubmit={start}>
          <label>Target role<input required maxLength={80} value={form.role} onChange={set('role')} /></label>
          <label>Interview type
            <select value={form.category} onChange={set('category')}>
              {Object.entries(CATEGORIES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </label>
          <label>Main questions (each has one follow-up)
            <select value={form.questionCount} onChange={set('questionCount')}>
              {[1, 2, 3, 4, 5].map((n) => <option key={n}>{n}</option>)}
            </select>
          </label>
          <label>How you will answer
            <select value={mode} onChange={(e) => setMode(e.target.value)}>
              <option value="video">Video and voice</option><option value="voice">Voice only</option><option value="text">Typing</option>
            </select>
          </label>
          <Notice>{error}</Notice>
          <button className="btn" disabled={busy}>{busy ? 'Preparing…' : 'Start interview'}</button>
          <p className="muted small-text">Speech recognition works best in Chrome or Edge, which may send audio to the browser maker's speech service. Video stays on your device.</p>
        </form>
        <section className="card">
          <h3>Past interviews</h3>
          <Notice>{history.error}</Notice>
          {history.data?.length === 0 && <p className="muted">No interviews yet.</p>}
          <ul className="plain">
            {history.data?.map((s) => (
              <li key={s.id}>
                <Link to={`/interview/${s.id}`}>{CATEGORIES[s.category] || s.category}</Link>{' '}
                <span className="muted">{new Date(s.createdAt).toLocaleDateString()} · {s.status === 'active' ? 'in progress' : s.overallScore != null ? `score ${s.overallScore}` : 'no answers'}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </>
  )
}
