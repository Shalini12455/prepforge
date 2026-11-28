import { useState } from 'react'
import { api } from '../api.js'
import { useApi } from '../hooks.js'
import { Bar, List, Notice, Score } from '../components/Ui.jsx'

export default function Resume() {
  const [file, setFile] = useState(null)
  const [job, setJob] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const history = useApi('/api/resume/history')

  async function submit(event) {
    event.preventDefault()
    if (!file) return setError('Choose a PDF file first.')
    if (file.size > 2 * 1024 * 1024) return setError('File must be 2 MB or smaller.')
    setBusy(true)
    setError('')
    setResult(null)
    const body = new FormData()
    body.append('file', file)
    body.append('jobDescription', job)
    try {
      setResult(await api('/api/resume/analyze', { method: 'POST', body }))
      history.reload()
    } catch (e) {
      setError(e.message)
    }
    setBusy(false)
  }

  return (
    <>
      <h1>Resume ATS score</h1>
      <p className="muted">A transparent estimate of keyword screening. Real applicant tracking systems differ.</p>
      <div className="grid two">
        <form className="card" onSubmit={submit}>
          <label>Resume (PDF, up to 2 MB)
            <input type="file" accept="application/pdf,.pdf" onChange={(e) => setFile(e.target.files[0] || null)} />
          </label>
          <label>Job description (recommended)
            <textarea rows={10} maxLength={10000} value={job} onChange={(e) => setJob(e.target.value)} placeholder="Paste the job description here" />
          </label>
          <Notice>{error}</Notice>
          <button className="btn" disabled={busy}>{busy ? 'Analysing…' : 'Check my resume'}</button>
          <p className="muted small-text">Your file is read in memory and not stored. If the server has an AI key, the text is sent to Google Gemini for suggestions.</p>
        </form>

        <section className="card">
          {!result && <p className="muted">Your score will appear here.</p>}
          {result && (
            <>
              <Score value={result.score} label="out of 100" />
              {result.breakdown.map((b) => <Bar key={b.name} label={b.name} value={b.score} max={b.max} note={`${b.score}/${b.max} · ${b.detail}`} />)}
              {result.matchedKeywords.length > 0 && <><h4>Found keywords</h4><p>{result.matchedKeywords.map((k) => <span className="tag good" key={k}>{k}</span>)}</p></>}
              {result.missingKeywords.length > 0 && <><h4>Missing keywords</h4><p>{result.missingKeywords.map((k) => <span className="tag bad" key={k}>{k}</span>)}</p></>}
              <List title="What to fix" items={result.suggestions} />
              {result.aiReview && (
                <div className="review">
                  <h3>AI review</h3>
                  <p>{String(result.aiReview.summary ?? '')}</p>
                  <List title="Suggested edits" items={Array.isArray(result.aiReview.improvements) ? result.aiReview.improvements : []} />
                </div>
              )}
            </>
          )}
        </section>
      </div>
      {history.data?.length > 0 && (
        <section className="card">
          <h3>Previous checks</h3>
          <ul className="plain">
            {history.data.map((r) => <li key={r.id}><strong>{r.score}</strong> {r.fileName} <span className="muted">{new Date(r.createdAt).toLocaleString()}</span></li>)}
          </ul>
        </section>
      )}
    </>
  )
}
