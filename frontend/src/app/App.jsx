import { useSession } from '../features/auth/hooks/useSession.js'
import GuestAuth from '../features/auth/components/GuestAuth.jsx'
import Catalog from '../features/catalog/components/Catalog.jsx'
import TravelerWorkspace from '../features/recommendations/components/TravelerWorkspace.jsx'
import { ErrorState, LoadingState } from '../components/feedback/StateFeedback.jsx'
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
      <main id="main-content" className="container app-main">
        {status === 'checking' && (
          <LoadingState message="Đang kiểm tra phiên…" className="session-message" />
        )}
        {status === 'error' && (
          <ErrorState
            message="Không thể kiểm tra phiên. Vui lòng thử lại."
            onRetry={retryCheck}
            className="session-message"
          />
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
