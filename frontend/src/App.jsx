import { useCallback, useState } from 'react'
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

  return (
    <>
      <header className="site-header">
        <div className="container brand">
          <span className="brand-mark" aria-hidden="true">T</span>TravelMate
          {session && (
            <div className="account">
              <span>{session.email}</span>
            </div>
          )}
        </div>
      </header>
      <main className="container">
        {!session && <SignInForm notice={notice} onSignedIn={onSignedIn} />}
        {session && (
          <>
            {session.role === 'ADMINISTRATOR' ? <Catalog /> : (
              <SavedTrips key={session.email} onSessionEnded={sessionEnded} />
            )}
          </>
        )}
      </main>
    </>
  )
}
