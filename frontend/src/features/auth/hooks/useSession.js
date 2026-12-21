import { useCallback, useEffect, useState } from 'react'
import { getSession, signOut } from '../api/authApi.js'

function screenPath(session) {
  if (!session) return window.location.pathname === '/register' ? '/register' : '/sign-in'
  return session.role === 'ADMINISTRATOR' ? '/catalog' : '/trips'
}

export function useSession() {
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

  const retryCheck = useCallback(() => {
    setStatus('checking')
  }, [])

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

  const onSignedIn = useCallback((identity) => {
    setNotice('')
    resolveSession(identity)
  }, [resolveSession])

  const onSignOut = useCallback(async () => {
    setLogout({ pending: true, error: '' })
    try {
      await signOut()
      setNotice('')
      resolveSession(null)
      setLogout({ pending: false, error: '' })
    } catch (error) {
      setLogout({ pending: false, error: error.message })
    }
  }, [resolveSession])

  return {
    session,
    status,
    notice,
    logout,
    retryCheck,
    sessionEnded,
    onSignedIn,
    onSignOut,
  }
}
