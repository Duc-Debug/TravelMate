import { useState } from 'react'
import FormField from '../../../shared/ui/FormField.jsx'
import { signIn } from '../api/authApi.js'

export default function SignInForm({ notice, onSignedIn }) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState(null)

  async function submit(event) {
    event.preventDefault()
    const values = new FormData(event.currentTarget)
    setPending(true)
    setError(null)
    try {
      onSignedIn(await signIn(values.get('email'), values.get('password')))
    } catch (failure) {
      setError(failure)
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="sign-in-shell">
      <section className="sign-in stack" aria-labelledby="sign-in-title">
        <div className="sign-in-header">
          <span className="badge">Trợ lý lịch trình Đà Nẵng</span>
          <h1 id="sign-in-title">Đăng nhập</h1>
          <p className="sign-in-subtitle">Tiếp tục quản lý chuyến đi và lịch trình cá nhân của bạn.</p>
        </div>
        {notice && <p className="alert alert-info" role="status">{notice}</p>}
        <form className="glass-panel sign-in-form" onSubmit={submit} aria-busy={pending}>
          {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
          <FormField label="Email" error={error?.fields?.email} errorId="email-error">
            <input
              name="email"
              type="email"
              required
              maxLength={254}
              autoComplete="username"
              placeholder="traveler@example.test"
              aria-invalid={Boolean(error?.fields?.email)}
              aria-describedby={error?.fields?.email ? 'email-error' : undefined}
            />
          </FormField>
          <FormField label="Mật khẩu" error={error?.fields?.password} errorId="password-error">
            <input
              name="password"
              type="password"
              required
              maxLength={256}
              autoComplete="current-password"
              placeholder="Nhập mật khẩu"
              aria-invalid={Boolean(error?.fields?.password)}
              aria-describedby={error?.fields?.password ? 'password-error' : undefined}
            />
          </FormField>
          <button type="submit" className="btn-primary btn-block" disabled={pending}>
            {pending ? 'Đang đăng nhập…' : 'Đăng nhập'}
          </button>
        </form>
      </section>
    </div>
  )
}
