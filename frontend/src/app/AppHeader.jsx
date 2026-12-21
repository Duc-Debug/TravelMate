export default function AppHeader({ session, status, logoutPending, onSignOut }) {
  const roleLabel = session?.role === 'ADMINISTRATOR' ? 'Quản trị viên' : 'Khách du lịch'

  return (
    <header className="site-header">
      <div className="container brand">
        <div className="brand-identity">
          <span className="brand-mark" aria-hidden="true">T</span>
          <span>TravelMate</span>
        </div>
        {session && status === 'ready' && (
          <div className="account">
            <span className="badge badge-neutral">{roleLabel}</span>
            <span className="account-email">{session.email}</span>
            <button
              type="button"
              className="btn-secondary btn-sm"
              disabled={logoutPending}
              onClick={onSignOut}
            >
              {logoutPending ? 'Đang đăng xuất…' : 'Đăng xuất'}
            </button>
          </div>
        )}
      </div>
    </header>
  )
}
