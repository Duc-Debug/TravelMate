export default function AppHeader({ session, status, logoutPending, onSignOut }) {
  return (
    <header className="site-header">
      <div className="container brand">
        <span className="brand-mark" aria-hidden="true">T</span>TravelMate
        {session && status === 'ready' && (
          <div className="account">
            <span>{session.email}</span>
            <button type="button" disabled={logoutPending} onClick={onSignOut}>
              {logoutPending ? 'Đang đăng xuất…' : 'Đăng xuất'}
            </button>
          </div>
        )}
      </div>
    </header>
  )
}
