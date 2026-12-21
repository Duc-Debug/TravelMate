import { useSession } from '../features/auth/hooks/useSession.js'
import GuestAuth from '../features/auth/components/GuestAuth.jsx'
import Catalog from '../features/catalog/components/Catalog.jsx'
import TravelerWorkspace from '../features/recommendations/components/TravelerWorkspace.jsx'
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
      <a className="skip-link" href="#main-content">Chuyển đến nội dung chính</a>
      <AppHeader
        session={session}
        status={status}
        logoutPending={logout.pending}
        onSignOut={onSignOut}
      />
      <main id="main-content" className="container">
        {status === 'checking' && (
          <div className="loading-state session-message" role="status">
            <span className="loading-dot" aria-hidden="true" />
            <span>Đang kiểm tra phiên…</span>
          </div>
        )}
        {status === 'error' && (
          <div className="message session-message">
            <p className="alert alert-danger" role="alert">Không thể kiểm tra phiên. Vui lòng thử lại.</p>
            <button type="button" className="btn-primary" onClick={retryCheck}>Thử lại</button>
          </div>
        )}
        {status === 'ready' && !session && <GuestAuth notice={notice} onSignedIn={onSignedIn} />}
        {status === 'ready' && session && (
          <>
            {logout.error && <p className="alert alert-danger session-message" role="alert">{logout.error}</p>}
            {session.role === 'ADMINISTRATOR' ? <Catalog onSessionEnded={sessionEnded} /> : (
              <TravelerWorkspace key={session.email} onSessionEnded={sessionEnded} />
            )}
          </>
        )}
      </main>
    </>
  )
}
