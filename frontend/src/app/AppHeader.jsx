import { LogOut, ShieldCheck, User } from 'lucide-react'
import Button from '../components/ui/Button'

export default function AppHeader({ session, status, logoutPending, onSignOut }) {
  const isAdmin = session?.role === 'ADMINISTRATOR'
  const roleLabel = isAdmin ? 'Quản trị viên' : 'Khách du lịch'

  return (
    <header className="site-header">
      <div className="container brand">
        <div className="brand-identity">
          <span className="brand-mark" aria-hidden="true">T</span>
          <div className="brand-copy">
            <span>TravelMate</span>
            <span className="brand-tag">Ocean Glass</span>
          </div>
        </div>
        {session && status === 'ready' && (
          <div className="account">
            <span className="badge badge-neutral">
              {isAdmin ? <ShieldCheck size={14} aria-hidden="true" /> : <User size={14} aria-hidden="true" />}
              <span>{roleLabel}</span>
            </span>
            <span className="account-email" title={session.email}>{session.email}</span>
            <Button
              variant="glass"
              size="sm"
              loading={logoutPending}
              onClick={onSignOut}
            >
              <LogOut size={15} aria-hidden="true" />
              <span>{logoutPending ? 'Đang đăng xuất…' : 'Đăng xuất'}</span>
            </Button>
          </div>
        )}
      </div>
    </header>
  )
}
