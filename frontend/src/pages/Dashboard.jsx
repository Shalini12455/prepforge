import { Link } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import { useApi } from '../hooks.js'
import { Bar, Loading, Notice } from '../components/Ui.jsx'

export default function Dashboard() {
  const { user } = useAuth()
  const { data, error, loading, reload } = useApi('/api/dashboard')

  if (loading) return <Loading />
  if (!data) return <div className="center-box"><Notice>{error}</Notice><button className="btn" onClick={reload}>Try again</button></div>

  const stats = [
    ['Problems solved', `${data.solved}/${data.totalProblems}`],
    ['Day streak', data.streak],
    ['Interview average', data.averageScore ?? '–'],
    ['Resume score', data.resumeScore ?? '–'],
  ]

  return (
    <>
      <h1>Hello, {user.name.split(' ')[0]}</h1>
      <div className="grid stats">
        {stats.map(([label, value]) => (
          <div className="card stat" key={label}><strong>{value}</strong><span className="muted">{label}</span></div>
        ))}
      </div>

      <section className="card">
        <h3>Last 12 weeks</h3>
        <div className="heatmap">
          {Object.entries(data.activity).map(([day, count]) => (
            <i key={day} data-level={Math.min(count, 4)} title={`${day}: ${count} activities`} />
          ))}
        </div>
      </section>

      <div className="grid two">
        <section className="card">
          <h3>Focus areas</h3>
          {data.topics.slice(0, 5).map((t) => <Bar key={t.topic} label={t.topic} value={t.mastery} note={`${t.status}, ${t.mastery}%`} />)}
          <Link to="/roadmap">Open your weekly roadmap →</Link>
        </section>
        <section className="card">
          <h3>Due for review</h3>
          {data.dueForReview.length === 0 && <p className="muted">Nothing is due. Solved problems return here after a few days.</p>}
          <ul className="plain">
            {data.dueForReview.map((p) => <li key={p.id}><Link to={`/problems/${p.id}`}>{p.title}</Link> <span className="muted">{p.topic}</span></li>)}
          </ul>
          <div className="actions">
            <Link className="btn" to="/problems">Practise coding</Link>
            <Link className="btn ghost" to="/interview">Start mock interview</Link>
          </div>
        </section>
      </div>
    </>
  )
}
