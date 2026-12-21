import { EmptyState, ErrorState, LoadingState } from '../../components/feedback/StateFeedback.jsx'

export default function AsyncState({
  status,
  isEmpty,
  loadingMessage,
  errorMessage,
  emptyMessage,
  onRetry,
  className = '',
  children,
}) {
  if (status === 'loading') {
    return <LoadingState message={loadingMessage} className={className} />
  }

  if (status === 'error') {
    return <ErrorState message={errorMessage} onRetry={onRetry} className={className} />
  }

  if (isEmpty) {
    return <EmptyState title={emptyMessage} className={className} />
  }

  return children
}
