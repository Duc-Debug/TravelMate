import { useState } from 'react'
import { UserPlus } from 'lucide-react'
import Button from '../../../components/ui/Button'
import GlassSurface from '../../../components/ui/GlassSurface'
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
          <span className="badge">Thành viên mới</span>
          <h1 id="register-title">Tạo tài khoản</h1>
          <p className="sign-in-subtitle">Đăng ký để lưu các chuyến đi của bạn.</p>
        </div>
        <GlassSurface as="form" strong className="sign-in-form" onSubmit={submit} aria-busy={pending}>
          {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
          <CredentialsFields errors={error?.fields} registering pending={pending} />
          <Button type="submit" variant="primary" size="lg" block loading={pending}>
            <UserPlus size={18} aria-hidden="true" />
            <span>{pending ? 'Đang đăng ký…' : 'Đăng ký'}</span>
          </Button>
        </GlassSurface>
        <p className="auth-switch">Đã có tài khoản? <a href="/sign-in">Đăng nhập</a></p>
      </section>
    </div>
  )
}
