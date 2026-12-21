import { useState } from 'react'
import { signIn } from './api.js'

export default function SignInForm({ notice, onSignedIn }) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState(null)

  async function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    const values = new FormData(form)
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
    <section className="sign-in" aria-labelledby="sign-in-title">
      <h1 id="sign-in-title">Đăng nhập</h1>
      {notice && <p role="status">{notice}</p>}
      <form className="message sign-in-form" onSubmit={submit} aria-busy={pending}>
        {error && <p role="alert">{error.message}</p>}
        <label className="form-field">
          Email
          <input name="email" type="email" required maxLength={254} autoComplete="username"
            aria-invalid={Boolean(error?.fields?.email)}
            aria-describedby={error?.fields?.email ? 'email-error' : undefined} />
        </label>
        {error?.fields?.email && <p id="email-error">{error.fields.email}</p>}
        <label className="form-field">
          Mật khẩu
          <input name="password" type="password" required maxLength={256} autoComplete="current-password"
            aria-invalid={Boolean(error?.fields?.password)}
            aria-describedby={error?.fields?.password ? 'password-error' : undefined} />
        </label>
        {error?.fields?.password && <p id="password-error">{error.fields.password}</p>}
        <button type="submit" disabled={pending}>{pending ? 'Đang đăng nhập…' : 'Đăng nhập'}</button>
      </form>
    </section>
  )
}
