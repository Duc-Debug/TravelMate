import { useId, useState } from 'react'
import FormField from './FormField.jsx'

export default function RenameForm({ label, value, save, onSaved, onSessionEnded }) {
  const [editing, setEditing] = useState(false)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const errorId = useId()

  async function submit(event) {
    event.preventDefault()
    const name = event.currentTarget.elements.newName.value.trim()
    if (!name) {
      setError('Tên không được để trống.')
      return
    }
    setPending(true)
    setError('')
    try {
      await save(name)
      onSaved()
    } catch (failure) {
      if (failure.status === 401) {
        onSessionEnded()
      } else {
        setError(failure.message || 'Không lưu được thay đổi. Hãy thử lại.')
      }
    } finally {
      setPending(false)
    }
  }

  if (!editing) {
    return (
      <button type="button" className="btn-ghost btn-sm" aria-label={`Đổi tên ${value}`}
        onClick={() => setEditing(true)}>
        Đổi tên
      </button>
    )
  }

  return (
    <form onSubmit={submit}>
      <FormField label={label} error={error} errorId={errorId}>
        <input name="newName" defaultValue={value} required autoFocus disabled={pending}
          aria-invalid={Boolean(error)} aria-describedby={error ? errorId : undefined} />
      </FormField>
      <button className="btn-primary btn-sm" disabled={pending}>{pending ? 'Đang lưu…' : 'Lưu'}</button>
      <button type="button" className="btn-ghost btn-sm" disabled={pending}
        onClick={() => { setEditing(false); setError('') }}>
        Hủy
      </button>
    </form>
  )
}
