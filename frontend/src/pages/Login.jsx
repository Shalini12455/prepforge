import { useState } from 'react'
import { Navigate, useLocation, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import { Notice } from '../components/Ui.jsx'

export default function Login() {
  const { user, signIn } = useAuth()
  const location = useLocation()
  const [params] = useSearchParams()
  const [mode, setMode] = useState(params.get('mode') === 'register' ? 'register' : 'login')
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to={location.state?.from || '/'} replace />

  const field = (name) => ({ value: form[name], onChange: (e) => setForm({ ...form, [name]: e.target.value }) })

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await signIn(mode, mode === 'login' ? { email: form.email, password: form.password } : form)
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  return (
    <form className="card auth" onSubmit={submit}>
      <h2>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h2>
      <div className="tabs">
        {['login', 'register'].map((m) => (
          <button type="button" key={m} className={mode === m ? 'active' : ''} onClick={() => { setMode(m); setError('') }}>
            {m === 'login' ? 'Log in' : 'Register'}
          </button>
        ))}
      </div>
      {mode === 'register' && <label>Name<input required maxLength={60} autoComplete="name" {...field('name')} /></label>}
      <label>Email<input type="email" required maxLength={120} autoComplete="email" {...field('email')} /></label>
      <label>Password
        <input type="password" required minLength={mode === 'register' ? 8 : 1} maxLength={72}
          autoComplete={mode === 'login' ? 'current-password' : 'new-password'} {...field('password')} />
      </label>
      <Notice>{error}</Notice>
      <button className="btn" disabled={busy}>{busy ? 'Please wait…' : mode === 'login' ? 'Log in' : 'Create account'}</button>
    </form>
  )
}
