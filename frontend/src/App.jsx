import { useCallback, useState } from 'react'
import { signOut } from './api.js'
import Catalog from './Catalog.jsx'
import SignInForm from './SignInForm.jsx'
import SavedTrips from './SavedTrips.jsx'

function screenPath(session) {
  if (!session) return '/sign-in'
  return session.role === 'ADMINISTRATOR' ? '/catalog' : '/trips'
}

export default function App() {
  const [session, setSession] = useState(null)
  const [notice, setNotice] = useState('')
  const [logout, setLogout] = useState({ pending: false, error: '' })

  const resolveSession = useCallback((identity) => {
    const path = screenPath(identity)
    if (window.location.pathname !== path) window.history.replaceState(null, '', path)
    setSession(identity)
  }, [])

  const sessionEnded = useCallback(() => {
    setNotice('Phiên đã kết thúc. Vui lòng đăng nhập lại.')
    resolveSession(null)
  }, [resolveSession])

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
          {session && (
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
        {!session && <SignInForm notice={notice} onSignedIn={onSignedIn} />}
        {session && (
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
