import { useId } from 'react'
import FormField from '../../../shared/ui/FormField.jsx'

export default function CredentialsFields({ errors, initialEmail = '', registering = false, pending = false }) {
  const emailErrorId = useId()
  const passwordErrorId = useId()

  return (
    <>
      <FormField label="Email" error={errors?.email} errorId={emailErrorId}>
        <input
          name="email"
          type="email"
          required
          readOnly={pending}
          maxLength={254}
          autoComplete="username"
          defaultValue={initialEmail}
          autoFocus={Boolean(initialEmail)}
          placeholder={registering ? undefined : 'traveler@example.test'}
          aria-invalid={Boolean(errors?.email)}
          aria-describedby={errors?.email ? emailErrorId : undefined}
        />
      </FormField>
      <FormField label="Mật khẩu" error={errors?.password} errorId={passwordErrorId}>
        <input
          name="password"
          type="password"
          required
          readOnly={pending}
          maxLength={256}
          autoComplete={registering ? 'new-password' : 'current-password'}
          placeholder="Nhập mật khẩu"
          aria-invalid={Boolean(errors?.password)}
          aria-describedby={errors?.password ? passwordErrorId : undefined}
        />
      </FormField>
    </>
  )
}
