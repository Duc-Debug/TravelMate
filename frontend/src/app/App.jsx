import { useSession } from '../features/auth/hooks/useSession.js'
import SignInForm from '../features/auth/components/SignInForm.jsx'
import Catalog from '../features/catalog/components/Catalog.jsx'
import SavedTrips from '../features/trips/components/SavedTrips.jsx'
import AppHeader from './AppHeader.jsx'

export default function App() {
  const {
    session,
    status,
    notice,
    logout,
    retryCheck,
    sessionEnded,
    onSignedIn,
    onSignOut,
  } = useSession()

  return (
    <>
      <AppHeader
        session={session}
        status={status}
        logoutPending={logout.pending}
        onSignOut={onSignOut}
      />
      <main className="container">
        {status === 'checking' && <p className="session-message" role="status">Đang kiểm tra phiên…</p>}
        {status === 'error' && (
          <div className="message session-message">
            <p role="alert">Không thể kiểm tra phiên. Vui lòng thử lại.</p>
            <button type="button" onClick={retryCheck}>Thử lại</button>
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
