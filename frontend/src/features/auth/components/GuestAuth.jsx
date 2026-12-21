import { useState } from 'react'
import RegisterTravelerForm from './RegisterTravelerForm.jsx'
import SignInForm from './SignInForm.jsx'

export default function GuestAuth({ notice, onSignedIn }) {
  const [registeredEmail, setRegisteredEmail] = useState('')

  function onRegistered(email) {
    window.history.replaceState(null, '', '/sign-in')
    setRegisteredEmail(email)
  }

  if (window.location.pathname === '/register') {
    return <RegisterTravelerForm onRegistered={onRegistered} />
  }

  return (
    <SignInForm
      initialEmail={registeredEmail}
      notice={registeredEmail ? 'Tài khoản đã được tạo. Đăng nhập để tiếp tục.' : notice}
      onSignedIn={onSignedIn}
    />
  )
}
