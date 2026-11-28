import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useApi } from '../hooks.js'
import { Loading, Notice } from '../components/Ui.jsx'

export default function Problems() {
  const { data, error, loading } = useApi('/api/problems')
  const [filter, setFilter] = useState({ q: '', topic: '', difficulty: '' })

  if (loading) return <Loading />
  if (!data) return <Notice>{error}</Notice>

  const topics = [...new Set(data.map((p) => p.topic))].sort()
  const shown = data.filter((p) =>
    p.title.toLowerCase().includes(filter.q.toLowerCase()) &&
    (!filter.topic || p.topic === filter.topic) &&
    (!filter.difficulty || p.difficulty === filter.difficulty))
  const set = (key) => (e) => setFilter({ ...filter, [key]: e.target.value })

  return (
    <>
      <h1>DSA practice</h1>
      <p className="muted">{data.filter((p) => p.solved).length} of {data.length} solved</p>
      <div className="filters">
        <input aria-label="Search" placeholder="Search problems" value={filter.q} onChange={set('q')} />
        <select aria-label="Topic" value={filter.topic} onChange={set('topic')}>
          <option value="">All topics</option>
          {topics.map((t) => <option key={t}>{t}</option>)}
        </select>
        <select aria-label="Difficulty" value={filter.difficulty} onChange={set('difficulty')}>
          <option value="">All levels</option><option>Easy</option><option>Medium</option>
        </select>
      </div>
      <div className="card table-wrap">
        <table>
          <thead><tr><th>Status</th><th>Problem</th><th>Topic</th><th>Level</th></tr></thead>
          <tbody>
            {shown.map((p) => (
              <tr key={p.id}>
                <td>{p.solved ? <span className="tag good">Solved</span> : <span className="muted">To do</span>}</td>
                <td><Link to={`/problems/${p.id}`}>{p.title}</Link></td>
                <td>{p.topic}</td>
                <td><span className={`tag ${p.difficulty}`}>{p.difficulty}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
        {shown.length === 0 && <p className="muted">No problems match these filters.</p>}
      </div>
    </>
  )
}
