import { AlertCircle, Compass, Loader2, RefreshCw } from 'lucide-react'
import Button from '../ui/Button'
import s from './feedback.module.css'

export function LoadingState({ message = 'Đang tải dữ liệu…', className = '' }) {
  return (
    <div className={`${s.loading} ${className}`.trim()} role="status" aria-live="polite">
      <Loader2 size={20} className={s.spin} aria-hidden="true" />
      <span>{message}</span>
    </div>
  )
}

export function EmptyState({
  title = 'Chưa có dữ liệu',
  message,
  actionLabel,
  onAction,
  className = '',
}) {
  return (
    <div className={`${s.empty} ${className}`.trim()} role="status">
      <div className={s.icon} aria-hidden="true">
        <Compass size={24} />
      </div>
      <strong>{title}</strong>
      {message && <p>{message}</p>}
      {actionLabel && onAction && (
        <Button variant="primary" onClick={onAction}>
          {actionLabel}
        </Button>
      )}
    </div>
  )
}

export function ErrorState({
  message = 'Đã xảy ra lỗi khi tải dữ liệu.',
  onRetry,
  retryLabel = 'Thử lại',
  className = '',
}) {
  return (
    <div className={`${s.errorBox} ${className}`.trim()} role="alert">
      <div className={s.errorHeader}>
        <AlertCircle size={20} aria-hidden="true" />
        <span>{message}</span>
      </div>
      {onRetry && (
        <div>
          <Button variant="primary" onClick={onRetry}>
            <RefreshCw size={16} aria-hidden="true" />
            <span>{retryLabel}</span>
          </Button>
        </div>
      )}
    </div>
  )
}
