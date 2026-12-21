import { useEffect, useId, useRef } from 'react'
import { X } from 'lucide-react'
import s from './dialog.module.css'

export default function Dialog({
  open,
  onClose,
  title,
  variant = 'dialog',
  children,
}) {
  const titleId = useId()
  const panelRef = useRef(null)
  const previousFocus = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    previousFocus.current = document.activeElement
    panelRef.current?.focus()

    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        event.stopPropagation()
        onClose?.()
      }
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      if (previousFocus.current instanceof HTMLElement) {
        previousFocus.current.focus()
      }
    }
  }, [open, onClose])

  if (!open) return null

  const isSheet = variant === 'sheet'

  return (
    <div
      className={`${s.backdrop} ${isSheet ? s.sheetBackdrop : ''}`}
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose?.()
      }}
    >
      <div
        ref={panelRef}
        className={isSheet ? s.sheet : s.dialog}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
      >
        <div className={s.header}>
          <h2 id={titleId} className={s.title}>{title}</h2>
          <button
            type="button"
            className={s.closeBtn}
            onClick={onClose}
            aria-label="Đóng hộp thoại"
          >
            <X size={18} aria-hidden="true" />
          </button>
        </div>
        {children}
      </div>
    </div>
  )
}
