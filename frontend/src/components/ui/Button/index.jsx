import { Loader2 } from 'lucide-react'
import s from './button.module.css'

export default function Button({
  variant = 'primary',
  size = 'md',
  type = 'button',
  loading = false,
  block = false,
  disabled = false,
  className = '',
  children,
  ...props
}) {
  const classes = [
    s.btn,
    s[variant] || s.primary,
    s[size] || s.md,
    block ? s.block : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <button
      type={type}
      className={classes}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...props}
    >
      {loading && <Loader2 size={16} className={s.spin} aria-hidden="true" />}
      {children}
    </button>
  )
}
