import { useEffect, useRef, useState } from 'react'
import { useParams } from 'react-router-dom'
import { api } from '../api.js'
import { storage, useApi } from '../hooks.js'
import CodeEditor from '../components/CodeEditor.jsx'
import RunResults from '../components/RunResults.jsx'
import { List, Loading, Notice } from '../components/Ui.jsx'
import { runCode } from '../runner/runner.js'

export default function ProblemSolve() {
  const { id } = useParams()
  const { data: problem, error, loading } = useApi(`/api/problems/${id}`)
  if (loading) return <Loading />
  if (!problem) return <Notice>{error}</Notice>
  return <Workspace key={problem.id} problem={problem} />
}

function Workspace({ problem }) {
  const [language, setLanguage] = useState(storage.get('prepforge.language') === 'python' ? 'python' : 'javascript')
  const key = `prepforge.code.${problem.id}.${language}`
  const [code, setCode] = useState(() => storage.get(key) ?? problem.starter[language])
  const [outcome, setOutcome] = useState(null)
  const [busy, setBusy] = useState('')
  const [message, setMessage] = useState(null)
  const [review, setReview] = useState(null)
  const [hints, setHints] = useState(0)
  const opened = useRef(Date.now())
  const [, tick] = useState(0)

  useEffect(() => {
    const timer = setInterval(() => tick((n) => n + 1), 1000)
    return () => clearInterval(timer)
  }, [])
  const seconds = Math.floor((Date.now() - opened.current) / 1000)

  function edit(value) {
    setCode(value)
    storage.set(key, value)
  }

  function changeLanguage(next) {
    storage.set('prepforge.language', next)
    setLanguage(next)
    setCode(storage.get(`prepforge.code.${problem.id}.${next}`) ?? problem.starter[next])
    setOutcome(null)
    setReview(null)
  }

  async function execute(submit) {
    setBusy(submit ? 'submit' : 'run')
    setMessage(null)
    setOutcome(null)
    const result = await runCode(language, {
      code,
      functionName: problem.functionName[language],
      tests: submit ? problem.tests : problem.examples,
      compare: problem.compare,
    })
    setOutcome(result)
    // A runner that failed to load is not an attempt, but a crash or timeout is.
    const loadFailure = result.error && /load|restarted/.test(result.error)
    if (submit && !loadFailure) {
      const passed = result.results?.filter((r) => r.pass).length ?? 0
      try {
        const saved = await api(`/api/problems/${problem.id}/attempts`, {
          method: 'POST',
          body: { language, code, passed, seconds: Math.min(seconds, 86400) },
        })
        setMessage(saved.solved
          ? { type: 'success', text: 'Accepted. Progress saved.' }
          : { type: 'info', text: 'Attempt saved. Not all tests passed yet.' })
      } catch (e) {
        setMessage({ type: 'error', text: e.message })
      }
    }
    setBusy('')
  }

  async function askReview() {
    setBusy('review')
    setMessage(null)
    try {
      setReview(await api(`/api/problems/${problem.id}/review`, { method: 'POST', body: { language, code } }))
    } catch (e) {
      setMessage({ type: 'error', text: e.message })
    }
    setBusy('')
  }

  return (
    <div className="split">
      <section className="card">
        <h2>{problem.title}</h2>
        <p><span className={`tag ${problem.difficulty}`}>{problem.difficulty}</span> <span className="tag">{problem.topic}</span></p>
        <p>{problem.description}</p>
        {problem.examples.map((ex, i) => (
          <pre className="console" key={i}>
            {problem.params.map((p, j) => `${p} = ${JSON.stringify(ex.args[j])}`).join('\n')}{`\nreturns ${JSON.stringify(ex.expected)}`}
          </pre>
        ))}
        {problem.hints.slice(0, hints).map((h) => <Notice type="info" key={h}>{h}</Notice>)}
        {hints < problem.hints.length && <button className="btn small ghost" onClick={() => setHints(hints + 1)}>Show a hint</button>}
        {review && (
          <div className="review">
            <h3>{review.source === 'ai' ? 'AI review' : 'Hints'}</h3>
            <p>{review.feedback}</p>
            {review.timeComplexity && <p className="muted">Time {review.timeComplexity}, space {review.spaceComplexity}</p>}
            <List title="Next step" items={review.hint ? [review.hint] : []} />
          </div>
        )}
      </section>
      <section>
        <div className="toolbar">
          <select aria-label="Language" value={language} onChange={(e) => changeLanguage(e.target.value)} disabled={Boolean(busy)}>
            <option value="javascript">JavaScript</option><option value="python">Python</option>
          </select>
          <span className="muted">{Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, '0')}</span>
          <span className="spacer" />
          <button className="btn small ghost" onClick={() => edit(problem.starter[language])}>Reset</button>
          <button className="btn small ghost" onClick={askReview} disabled={Boolean(busy)}>{busy === 'review' ? 'Reviewing…' : 'Review my code'}</button>
          <button className="btn small ghost" onClick={() => execute(false)} disabled={Boolean(busy)}>{busy === 'run' ? 'Running…' : 'Run examples'}</button>
          <button className="btn small" onClick={() => execute(true)} disabled={Boolean(busy)}>{busy === 'submit' ? 'Submitting…' : 'Submit'}</button>
        </div>
        <CodeEditor language={language} value={code} onChange={edit} />
        {busy && language === 'python' && !outcome && <p className="muted">The first Python run downloads the interpreter and can take a while.</p>}
        {message && <Notice type={message.type}>{message.text}</Notice>}
        <RunResults outcome={outcome} />
      </section>
    </div>
  )
}
