import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { useAuth } from './auth.jsx'
import Layout from './components/Layout.jsx'
import { Loading, ErrorBoundary } from './components/Ui.jsx'
import Landing from './pages/Landing.jsx'
import Login from './pages/Login.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Problems from './pages/Problems.jsx'
import Resume from './pages/Resume.jsx'
import Interview from './pages/Interview.jsx'
import InterviewSession from './pages/InterviewSession.jsx'
import Roadmap from './pages/Roadmap.jsx'

// Pages with the code editor are loaded only when opened.
const ProblemSolve = lazy(() => import('./pages/ProblemSolve.jsx'))
const Collab = lazy(() => import('./pages/Collab.jsx'))

function Private({ children }) {
  const { user } = useAuth()
  const location = useLocation()
  return user ? children : <Navigate to="/login" replace state={{ from: location.pathname }} />
}

export default function App() {
  const { user, loading, error, retry } = useAuth()
  const location = useLocation()

  if (loading) return <Loading label="Connecting to the server" />
  if (error) {
    return (
      <div className="center-box">
        <p>{error}</p>
        <button className="btn" onClick={retry}>Try again</button>
      </div>
    )
  }

  const page = (element) => <Private>{element}</Private>

  return (
    <Layout>
      <ErrorBoundary key={location.pathname}>
        <Suspense fallback={<Loading label="Loading editor" />}>
          <Routes>
            <Route path="/" element={user ? <Dashboard /> : <Landing />} />
            <Route path="/login" element={<Login />} />
            <Route path="/problems" element={page(<Problems />)} />
            <Route path="/problems/:id" element={page(<ProblemSolve />)} />
            <Route path="/resume" element={page(<Resume />)} />
            <Route path="/interview" element={page(<Interview />)} />
            <Route path="/interview/:id" element={page(<InterviewSession />)} />
            <Route path="/collab" element={page(<Collab />)} />
            <Route path="/collab/:room" element={page(<Collab />)} />
            <Route path="/roadmap" element={page(<Roadmap />)} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Suspense>
      </ErrorBoundary>
    </Layout>
  )
}
