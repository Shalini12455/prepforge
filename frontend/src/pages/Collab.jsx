import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import * as Y from 'yjs'
import { Awareness } from 'y-protocols/awareness'
import { MonacoBinding } from 'y-monaco'
import { api, socketUrl, token } from '../api.js'
import { useAuth } from '../auth.jsx'
import { useApi } from '../hooks.js'
import CodeEditor from '../components/CodeEditor.jsx'
import RunResults from '../components/RunResults.jsx'
import { Loading, Notice } from '../components/Ui.jsx'
import { RoomProvider } from '../collab/RoomProvider.js'
import { runCode } from '../runner/runner.js'

const COLORS = ['#ff6b6b', '#4dabf7', '#51cf66', '#ffb020', '#cc5de8', '#20c997', '#ff922b', '#748ffc']

export default function Collab() {
  const { room } = useParams()
  return room ? <Room key={room} room={room} /> : <Lobby />
}

function Lobby() {
  const navigate = useNavigate()
  const [code, setCode] = useState('')
  const join = (event) => {
    event.preventDefault()
    // Accept either a room code or a full invite link.
    navigate(`/collab/${encodeURIComponent(code.trim().replace(/\/+$/, '').split('/').pop())}`)
  }
  return (
    <>
      <h1>Code together</h1>
      <div className="grid two">
        <section className="card">
          <h3>Start a room</h3>
          <p className="muted">Up to 8 people can edit the same code, run it and chat.</p>
          <button className="btn" onClick={() => navigate(`/collab/${crypto.randomUUID().slice(0, 18)}`)}>Create room</button>
        </section>
        <form className="card" onSubmit={join}>
          <h3>Join a room</h3>
          <label>Room code or invite link<input required value={code} onChange={(e) => setCode(e.target.value)} /></label>
          <button className="btn ghost">Join</button>
        </form>
      </div>
    </>
  )
}

function Room({ room }) {
  const { user } = useAuth()
  const [shared, setShared] = useState(null)
  const [status, setStatus] = useState({ state: 'connecting' })
  const [editor, setEditor] = useState(null)
  const [people, setPeople] = useState([])
  const [messages, setMessages] = useState([])
  const [meta, setMeta] = useState({ language: 'javascript', problemId: '' })
  const [draft, setDraft] = useState('')
  const [problem, setProblem] = useState(null)
  const [outcome, setOutcome] = useState(null)
  const [running, setRunning] = useState(false)
  const [note, setNote] = useState('')
  const problems = useApi('/api/problems')

  useEffect(() => {
    const doc = new Y.Doc()
    const awareness = new Awareness(doc)
    awareness.setLocalStateField('user', { name: user.name, color: COLORS[doc.clientID % COLORS.length] })

    const readPeople = () => setPeople([...awareness.getStates()].filter(([, s]) => s.user).map(([id, s]) => ({ id, ...s.user })))
    const yMeta = doc.getMap('meta')
    const yChat = doc.getArray('chat')
    const readMeta = () => setMeta({ language: yMeta.get('language') || 'javascript', problemId: yMeta.get('problemId') || '' })
    const readChat = () => setMessages(yChat.toArray().slice(-100))
    awareness.on('change', readPeople)
    yMeta.observe(readMeta)
    yChat.observe(readChat)
    readPeople()

    const provider = new RoomProvider({
      url: socketUrl(`/ws/collab/${encodeURIComponent(room)}`),
      token: token.get(),
      doc,
      awareness,
      onStatus: (state, reason) => setStatus({ state, reason }),
    })
    setShared({ doc, awareness })
    return () => {
      provider.destroy()
      awareness.destroy()
      doc.destroy()
    }
  }, [room, user.name])

  useEffect(() => {
    if (!shared || !editor) return
    const model = editor.getModel()
    model.setEOL(0) // Always LF, so positions match on Windows and macOS.
    const binding = new MonacoBinding(shared.doc.getText('code'), model, new Set([editor]), shared.awareness)
    return () => binding.destroy()
  }, [shared, editor])

  useEffect(() => {
    let current = true
    setProblem(null)
    setOutcome(null)
    if (meta.problemId) {
      api(`/api/problems/${encodeURIComponent(meta.problemId)}`)
        .then((p) => current && setProblem(p))
        .catch((e) => current && setNote(e.message))
    }
    return () => { current = false }
  }, [meta.problemId])

  if (!shared) return <Loading label="Joining room" />

  const setShare = (key, value) => shared.doc.getMap('meta').set(key, value)
  // Names come from other users, so strip anything that could break out of the CSS string.
  const cursorCss = people.map((p) => {
    const id = Number(p.id)
    const color = /^#[0-9a-f]{6}$/i.test(p.color) ? p.color : COLORS[0]
    const name = String(p.name).replace(/[^\p{L}\p{N} ._-]/gu, '').slice(0, 30)
    return `.yRemoteSelection-${id}{background:${color}44}.yRemoteSelectionHead-${id}{border-color:${color}}.yRemoteSelectionHead-${id}::after{content:"${name}";background:${color}}`
  }).join('\n')

  function insertStarter() {
    const text = shared.doc.getText('code')
    if (text.length && !window.confirm('Replace the shared code for everyone?')) return
    shared.doc.transact(() => {
      text.delete(0, text.length)
      text.insert(0, problem.starter[meta.language])
    })
  }

  async function run(withTests) {
    setRunning(true)
    setOutcome(null)
    setOutcome(await runCode(meta.language, {
      code: shared.doc.getText('code').toString(),
      functionName: withTests ? problem.functionName[meta.language] : undefined,
      tests: withTests ? problem.tests : undefined,
      compare: problem?.compare,
    }))
    setRunning(false)
  }

  function sendMessage(event) {
    event.preventDefault()
    if (!draft.trim()) return
    shared.doc.getArray('chat').push([{ name: user.name, text: draft.trim().slice(0, 500) }])
    setDraft('')
  }

  async function copyLink() {
    try {
      await navigator.clipboard.writeText(window.location.href)
      setNote('Invite link copied.')
    } catch {
      setNote(`Share this link: ${window.location.href}`)
    }
  }

  return (
    <>
      <style>{cursorCss}</style>
      <div className="toolbar">
        <span className={`tag ${status.state === 'connected' ? 'good' : 'bad'}`}>{status.state}</span>
        {people.map((p) => <span className="person" key={p.id} style={{ borderColor: p.color }}>{p.name}</span>)}
        <span className="spacer" />
        <button className="btn small ghost" onClick={copyLink}>Copy invite link</button>
      </div>
      <Notice>{status.state === 'refused' ? status.reason : ''}</Notice>
      <Notice type="info">{note}</Notice>
      <div className="split collab">
        <section>
          <div className="toolbar">
            <select aria-label="Language" value={meta.language} onChange={(e) => setShare('language', e.target.value)}>
              <option value="javascript">JavaScript</option><option value="python">Python</option>
            </select>
            <select aria-label="Problem" value={meta.problemId} onChange={(e) => setShare('problemId', e.target.value)}>
              <option value="">Free coding</option>
              {problems.data?.map((p) => <option key={p.id} value={p.id}>{p.title}</option>)}
            </select>
            <span className="spacer" />
            {problem && <button className="btn small ghost" onClick={insertStarter}>Insert starter</button>}
            <button className="btn small ghost" disabled={running} onClick={() => run(false)}>Run</button>
            {problem && <button className="btn small" disabled={running} onClick={() => run(true)}>Run tests</button>}
          </div>
          <CodeEditor language={meta.language} onMount={setEditor} height="460px" />
          <p className="muted small-text">Run executes in your browser only. Read code from others before running it.</p>
          {running && <p className="muted">Running…</p>}
          <RunResults outcome={outcome} />
        </section>
        <aside>
          {problem && <div className="card"><h3>{problem.title}</h3><p>{problem.description}</p></div>}
          <div className="card chat">
            <h3>Chat</h3>
            <div className="messages">
              {messages.map((m, i) => <p key={i}><b>{String(m.name)}:</b> {String(m.text)}</p>)}
              {messages.length === 0 && <p className="muted">No messages yet.</p>}
            </div>
            <form onSubmit={sendMessage}>
              <input aria-label="Message" maxLength={500} value={draft} onChange={(e) => setDraft(e.target.value)} placeholder="Message" />
              <button className="btn small">Send</button>
            </form>
          </div>
        </aside>
      </div>
    </>
  )
}
