import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api.js'
import { useApi } from '../hooks.js'
import { Bar, Loading, Notice } from '../components/Ui.jsx'
import { CATEGORIES } from './Interview.jsx'

function taskLink(task) {
  if (task.type === 'DSA' || task.type === 'REVIEW') return `/problems/${task.ref}`
  return '/interview'
}

export default function Roadmap() {
  const { data, error, loading, setData } = useApi('/api/roadmap')
  const [perDay, setPerDay] = useState(2)
  const [busy, setBusy] = useState(false)
  const [problem, setProblem] = useState('')

  if (loading) return <Loading />
  if (!data) return <Notice>{error}</Notice>
  const { plan, topics } = data

  async function save(path, method, body) {
    setBusy(true)
    setProblem('')
    try {
      const updated = await api(path, { method, body })
      setData({ topics, plan: updated })
    } catch (e) {
      setProblem(e.message)
    }
    setBusy(false)
  }

  const tasks = plan?.days.flatMap((d) => d.tasks) ?? []
  const done = tasks.filter((t) => t.done).length
  const title = (t) => (t.type === 'INTERVIEW' ? t.title.replace(t.ref, CATEGORIES[t.ref] || t.ref) : t.title)

  return (
    <>
      <h1>Your learning roadmap</h1>
      <p className="muted">Built from your coding attempts and mock interview results. Generate a new plan each week.</p>
      <div className="toolbar">
        <label className="inline">Problems per day
          <select value={perDay} onChange={(e) => setPerDay(Number(e.target.value))}>{[1, 2, 3, 4].map((n) => <option key={n}>{n}</option>)}</select>
        </label>
        <button className="btn" disabled={busy}
          onClick={() => (!plan || window.confirm('Replace the current plan?')) && save('/api/roadmap', 'POST', { problemsPerDay: perDay })}>
          {plan ? 'Generate a new plan' : 'Generate my plan'}
        </button>
      </div>
      <Notice>{problem}</Notice>

      {plan && (
        <>
          <p>Focus this week: <b>{plan.focus.join(', ') || 'keeping your skills fresh'}</b></p>
          <Bar label="Plan progress" value={done} max={Math.max(tasks.length, 1)} note={`${done} of ${tasks.length} tasks`} />
          <div className="grid week">
            {plan.days.map((day) => (
              <section className="card" key={day.day}>
                <h3>Day {day.day}</h3>
                <p className="muted small-text">{day.date}</p>
                {day.tasks.map((task) => (
                  <div className={`task ${task.done ? 'done' : ''}`} key={task.id}>
                    <input type="checkbox" aria-label={`Done: ${title(task)}`} checked={task.done} disabled={busy}
                      onChange={(e) => save('/api/roadmap/tasks', 'PATCH', { taskId: task.id, done: e.target.checked })} />
                    <div><Link to={taskLink(task)}>{title(task)}</Link><div className="muted small-text">{task.reason}</div></div>
                  </div>
                ))}
              </section>
            ))}
          </div>
        </>
      )}

      <section className="card">
        <h3>Topic mastery</h3>
        <p className="muted small-text">60% problems solved plus 40% share of submissions that passed.</p>
        <div className="grid two">
          {topics.map((t) => <Bar key={t.topic} label={t.topic} value={t.mastery} note={`${t.status} · ${t.solved}/${t.total} solved`} />)}
        </div>
      </section>
    </>
  )
}
