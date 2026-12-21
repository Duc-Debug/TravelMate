import { useState } from 'react'
import { registerTraveler } from '../api/authApi.js'
import CredentialsFields from './CredentialsFields.jsx'

export default function RegisterTravelerForm({ onRegistered }) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState(null)

  async function submit(event) {
    event.preventDefault()
    if (pending) return

    const values = new FormData(event.currentTarget)
    const email = values.get('email')
    setPending(true)
    setError(null)
    try {
      await registerTraveler(email, values.get('password'))
    } catch (failure) {
      setError(failure)
      setPending(false)
      return
    }
    onRegistered(email)
  }

  return (
    <div className="sign-in-shell">
      <section className="sign-in stack" aria-labelledby="register-title">
        <div className="sign-in-header">
          <h1 id="register-title">Tạo tài khoản</h1>
          <p className="sign-in-subtitle">Đăng ký để lưu các chuyến đi của bạn.</p>
        </div>
        <form className="glass-panel sign-in-form" onSubmit={submit} aria-busy={pending}>
          {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
          <CredentialsFields errors={error?.fields} registering pending={pending} />
          <button type="submit" className="btn-primary btn-block" disabled={pending}>
            {pending ? 'Đang đăng ký…' : 'Đăng ký'}
          </button>
        </form>
        <p className="auth-switch">Đã có tài khoản? <a href="/sign-in">Đăng nhập</a></p>
      </section>
    </div>
  )
}
