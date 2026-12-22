import { Compass, LayoutGrid, LogOut, Route, ShieldCheck, User } from 'lucide-react'
import Button from '../components/ui/Button'
import styles from './AppHeader.module.css'

export default function AppHeader({
  session,
  status,
  activeTab,
  onTabChange,
  logoutPending,
  onSignOut,
}) {
  const isReady = Boolean(session && status === 'ready')
  const isAdmin = session?.role === 'ADMINISTRATOR'
  const roleLabel = isAdmin ? 'Quản trị viên' : 'Khách du lịch'

  return (
    <header className={styles.headerShell}>
      <div className={`container ${styles.glassBar}`}>
        <div className={styles.brand}>
          <span className={styles.brandMark} aria-hidden="true">T</span>
          <span className={styles.brandName}>TravelMate</span>
        </div>

        {isReady ? (
          <>
            <div className={styles.navWrap}>
              <nav className={styles.navTrack} aria-label="Điều hướng chính">
                {isAdmin ? (
                  <button
                    type="button"
                    className={styles.navItem}
                    aria-current="page"
                  >
                    <LayoutGrid size={17} aria-hidden="true" />
                    <span>Danh mục</span>
                  </button>
                ) : (
                  <>
                    <button
                      id="tab-trips"
                      type="button"
                      className={styles.navItem}
                      aria-current={activeTab === 'trips' ? 'page' : undefined}
                      aria-controls="panel-trips"
                      onClick={() => onTabChange('trips')}
                    >
                      <Route size={17} aria-hidden="true" />
                      <span>Chuyến đi</span>
                    </button>
                    <button
                      id="tab-recommendations"
                      type="button"
                      className={styles.navItem}
                      aria-current={activeTab === 'recommendations' ? 'page' : undefined}
                      aria-controls="panel-recommendations"
                      onClick={() => onTabChange('recommendations')}
                    >
                      <Compass size={17} aria-hidden="true" />
                      <span>Khám phá</span>
                    </button>
                  </>
                )}
              </nav>
            </div>

            <div className={styles.account}>
              <span className={styles.roleBadge}>
                {isAdmin ? (
                  <ShieldCheck size={14} aria-hidden="true" />
                ) : (
                  <User size={14} aria-hidden="true" />
                )}
                <span>{roleLabel}</span>
              </span>
              <span className={styles.accountEmail} title={session.email}>
                {session.email}
              </span>
              <Button
                variant="outline"
                size="sm"
                className={styles.logoutBtn}
                loading={logoutPending}
                onClick={onSignOut}
                aria-label={logoutPending ? 'Đang đăng xuất' : 'Đăng xuất'}
              >
                <LogOut size={15} aria-hidden="true" />
                <span className={styles.logoutLabel}>
                  {logoutPending ? 'Đang đăng xuất…' : 'Đăng xuất'}
                </span>
              </Button>
            </div>
          </>
        ) : (
          <div />
        )}
      </div>
    </header>
  )
}
