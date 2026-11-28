import { useCallback, useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api.js'
import { useApi } from '../hooks.js'
import { useSpeech, speak } from '../speech/useSpeech.js'
import { useCamera } from '../speech/useCamera.js'
import { List, Loading, Notice, Score } from '../components/Ui.jsx'
import { CATEGORIES } from './Interview.jsx'

function Feedback({ turn }) {
  const speech = turn.speech
  const fillers = Object.entries(speech.fillers || {}).map(([word, n]) => `${word} ×${n}`).join(', ')
  return (
    <div>
      <p><strong>Content score: {turn.score}/100</strong> <span className="tag">{turn.evaluatedBy === 'ai' ? 'AI feedback' : 'Rule-based feedback'}</span></p>
      <div className="metrics">
        <span>Clarity <b>{speech.clarity}</b></span>
        <span>Pace <b>{speech.wpm ? `${speech.wpm} wpm (${speech.pace})` : 'not measured'}</b></span>
        <span>Fillers <b>{speech.fillerCount}</b> {fillers && <small>({fillers})</small>}</span>
      </div>
      <List title="Strengths" items={turn.strengths} />
      <List title="Improve" items={turn.improvements} />
      <List title="Delivery tips" items={speech.tips} />
    </div>
  )
}

export default function InterviewSession() {
  const { id } = useParams()
  const [params] = useSearchParams()
  const mode = params.get('mode') || 'voice'
  const { data: session, error, loading, setData } = useApi(`/api/interviews/${id}`)
  const [answer, setAnswer] = useState('')
  const [busy, setBusy] = useState(false)
  const [problem, setProblem] = useState('')
  const [readAloud, setReadAloud] = useState(mode !== 'text')

  const append = useCallback((text) => setAnswer((a) => (a ? `${a} ${text}` : text)), [])
  const speech = useSpeech(append)
  const active = session?.status === 'active'
  const camera = useCamera(mode === 'video' && active)
  const question = session?.currentQuestion

  useEffect(() => {
    if (question && readAloud) speak(question)
    return () => window.speechSynthesis?.cancel()
  }, [question, readAloud])

  // Stop recording the video whenever the microphone stops.
  useEffect(() => { if (!speech.listening) camera.stopRecording() }, [speech.listening, camera.stopRecording])

  if (loading) return <Loading />
  if (!session) return <Notice>{error}</Notice>

  function toggleMic() {
    if (speech.listening) return speech.stop()
    window.speechSynthesis?.cancel()
    speech.start()
    if (mode === 'video') camera.record()
  }

  async function send(path, body) {
    setBusy(true)
    setProblem('')
    try {
      setData(await api(`/api/interviews/${id}${path}`, { method: 'POST', body }))
      setAnswer('')
      speech.reset()
    } catch (e) {
      setProblem(e.message)
    }
    setBusy(false)
  }

  const submit = () => send('/answers', {
    answer,
    durationSeconds: Math.min(speech.seconds(), 1800),
    turn: session.turns.length,
  })

  const last = session.turns.at(-1)
  const title = `${CATEGORIES[session.category] || session.category} · ${session.role}`

  if (!active) {
    return (
      <>
        <h1>Interview report</h1>
        <p className="muted">{title}</p>
        {session.turns.length === 0 ? <p>This interview ended without any answers.</p> : (
          <section className="card report">
            <Score value={session.overallScore} label="overall" />
            <Score value={session.clarity} label="clarity" />
            <div className="metrics">
              <span>Average pace <b>{session.wpm ? `${session.wpm} wpm` : 'not measured'}</b></span>
              <span>Fillers per 100 words <b>{session.fillersPer100}</b></span>
            </div>
          </section>
        )}
        {session.turns.map((turn, i) => (
          <details className="card" key={i}>
            <summary>{turn.isFollowUp ? 'Follow-up: ' : ''}{turn.question}</summary>
            <blockquote>{turn.answer}</blockquote>
            <Feedback turn={turn} />
          </details>
        ))}
        <div className="actions">
          <Link className="btn" to="/roadmap">Update my roadmap</Link>
          <Link className="btn ghost" to="/interview">New interview</Link>
        </div>
      </>
    )
  }

  return (
    <>
      <p className="muted">{title} · question {session.mainIndex + 1} of {session.questions.length}</p>
      <div className="split">
        <section className="card">
          {session.followUp && <span className="tag">Follow-up</span>}
          <h2>{question}</h2>
          <div className="actions">
            <button className="btn small ghost" onClick={() => speak(question)}>Hear it again</button>
            <label className="inline"><input type="checkbox" checked={readAloud} onChange={(e) => setReadAloud(e.target.checked)} /> Read questions aloud</label>
          </div>
          <label>Your answer
            <textarea rows={9} maxLength={6000} value={answer} onChange={(e) => setAnswer(e.target.value)}
              placeholder={mode === 'text' ? 'Type your answer' : 'Press "Start speaking", or type here'} />
          </label>
          {speech.interim && <p className="muted"><i>{speech.interim}</i></p>}
          {mode !== 'text' && !speech.supported && <Notice type="info">This browser has no speech recognition. Use Chrome or Edge, or type your answer.</Notice>}
          <Notice>{speech.error || problem}</Notice>
          <div className="actions">
            {mode !== 'text' && speech.supported && (
              <button className={`btn ${speech.listening ? 'danger' : 'ghost'}`} onClick={toggleMic} disabled={busy}>
                {speech.listening ? 'Stop speaking' : 'Start speaking'}
              </button>
            )}
            <button className="btn" onClick={submit} disabled={busy || speech.listening || !answer.trim()}>
              {busy ? 'Evaluating…' : 'Submit answer'}
            </button>
            <span className="spacer" />
            <button className="btn small ghost" disabled={busy || speech.listening}
              onClick={() => window.confirm('End this interview now?') && send('/finish')}>End interview</button>
          </div>
        </section>
        <section>
          {mode === 'video' && (
            <div className="card">
              <video ref={camera.videoRef} autoPlay muted playsInline className="preview" />
              <Notice type="info">{camera.error}</Notice>
              {camera.playback && !speech.listening && (<><h4>Your last recording</h4><video src={camera.playback} controls className="preview" /></>)}
            </div>
          )}
          {last && <div className="card"><h3>Feedback on your last answer</h3><Feedback turn={last} /></div>}
        </section>
      </div>
    </>
  )
}
