import { useCallback, useEffect, useState } from 'react'
import { getSession, signOut } from './api.js'
import Catalog from './Catalog.jsx'
import SignInForm from './SignInForm.jsx'
import SavedTrips from './SavedTrips.jsx'

function screenPath(session) {
  if (!session) return '/sign-in'
  return session.role === 'ADMINISTRATOR' ? '/catalog' : '/trips'
}

export default function App() {
  const [session, setSession] = useState(null)
  const [status, setStatus] = useState('checking')
  const [notice, setNotice] = useState('')
  const [logout, setLogout] = useState({ pending: false, error: '' })

  const resolveSession = useCallback((identity) => {
    const path = screenPath(identity)
    if (window.location.pathname !== path) window.history.replaceState(null, '', path)
    setSession(identity)
    setStatus('ready')
  }, [])

  const sessionEnded = useCallback(() => {
    setNotice('Phiên đã kết thúc. Vui lòng đăng nhập lại.')
    resolveSession(null)
  }, [resolveSession])

  useEffect(() => {
    if (status !== 'checking') return
    const controller = new AbortController()
    getSession(controller.signal).then((identity) => {
      if (controller.signal.aborted) return
      if (!identity && (session || ['/catalog', '/trips'].includes(window.location.pathname))) sessionEnded()
      else resolveSession(identity)
    }).catch(() => {
      if (!controller.signal.aborted) setStatus('error')
    })
    return () => controller.abort()
  }, [status, session, resolveSession, sessionEnded])

  useEffect(() => {
    if (!session || status !== 'ready') return
    const refresh = () => setStatus('checking')
    const timer = window.setTimeout(refresh, Math.max(1000, session.remainingMs))
    function restore(event) {
      if (event.persisted) refresh()
    }
    window.addEventListener('pageshow', restore)
    return () => {
      window.clearTimeout(timer)
      window.removeEventListener('pageshow', restore)
    }
  }, [session, status])

  function onSignedIn(identity) {
    setNotice('')
    resolveSession(identity)
  }

  async function onSignOut() {
    setLogout({ pending: true, error: '' })
    try {
      await signOut()
      setNotice('')
      resolveSession(null)
      setLogout({ pending: false, error: '' })
    } catch (error) {
      setLogout({ pending: false, error: error.message })
    }
  }

  return (
    <>
      <header className="site-header">
        <div className="container brand">
          <span className="brand-mark" aria-hidden="true">T</span>TravelMate
          {session && status === 'ready' && (
            <div className="account">
              <span>{session.email}</span>
              <button type="button" disabled={logout.pending} onClick={onSignOut}>
                {logout.pending ? 'Đang đăng xuất…' : 'Đăng xuất'}
              </button>
            </div>
          )}
        </div>
      </header>
      <main className="container">
        {status === 'checking' && <p className="session-message" role="status">Đang kiểm tra phiên…</p>}
        {status === 'error' && (
          <div className="message session-message">
            <p role="alert">Không thể kiểm tra phiên. Vui lòng thử lại.</p>
            <button type="button" onClick={() => setStatus('checking')}>Thử lại</button>
          </div>
        )}
        {status === 'ready' && !session && <SignInForm notice={notice} onSignedIn={onSignedIn} />}
        {status === 'ready' && session && (
          <>
            {logout.error && <p className="session-message" role="alert">{logout.error}</p>}
            {session.role === 'ADMINISTRATOR' ? <Catalog /> : (
              <SavedTrips key={session.email} onSessionEnded={sessionEnded} />
            )}
          </>
        )}
      </main>
    </>
  )
}
