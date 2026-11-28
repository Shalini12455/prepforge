import { useEffect, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../auth.jsx'

const LINKS = [
  ['/problems', 'DSA practice'],
  ['/interview', 'Mock interview'],
  ['/resume', 'Resume score'],
  ['/collab', 'Code together'],
  ['/roadmap', 'Roadmap'],
]

export default function Layout({ children }) {
  const { user, signOut } = useAuth()
  const [slow, setSlow] = useState(false)

  // A full reload clears page state, so the next person does not see it.
  function logOut() {
    signOut()
    window.location.assign('/')
  }

  useEffect(() => {
    const listener = (event) => setSlow(event.detail)
    window.addEventListener('api-slow', listener)
    return () => window.removeEventListener('api-slow', listener)
  }, [])

  return (
    <>
      <header className="topbar">
        <Link to="/" className="brand">Prep<span>Forge</span></Link>
        {user && (
          <nav>
            {LINKS.map(([to, label]) => <NavLink key={to} to={to}>{label}</NavLink>)}
          </nav>
        )}
        <div className="account">
          {user ? (
            <>
              <span className="muted-light">{user.name}</span>
              <button className="btn small ghost" onClick={logOut}>Log out</button>
            </>
          ) : (
            <Link className="btn small" to="/login">Log in</Link>
          )}
        </div>
      </header>
      {slow && <div className="banner" role="status">Still working. A sleeping free server can take about a minute to wake up.</div>}
      <main>{children}</main>
    </>
  )
}
