import { useState } from 'react'
import { ArrowRight } from 'lucide-react'
import Button from '../../../components/ui/Button'
import GlassSurface from '../../../components/ui/GlassSurface'
import CredentialsFields from './CredentialsFields.jsx'
import { signIn } from '../api/authApi.js'

export default function SignInForm({ notice, onSignedIn, initialEmail = '' }) {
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
        <GlassSurface as="form" strong className="sign-in-form" onSubmit={submit} aria-busy={pending}>
          {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
          <CredentialsFields errors={error?.fields} initialEmail={initialEmail} />
          <Button type="submit" variant="primary" size="lg" block loading={pending}>
            <span>{pending ? 'Đang đăng nhập…' : 'Đăng nhập'}</span>
            {!pending && <ArrowRight size={18} aria-hidden="true" />}
          </Button>
        </GlassSurface>
        <p className="auth-switch">Chưa có tài khoản? <a href="/register">Đăng ký</a></p>
      </section>
    </div>
  )
}
