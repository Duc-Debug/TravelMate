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
    return <p className={className || undefined} role="status">{loadingMessage}</p>
  }

  if (status === 'error') {
    return (
      <div className={className ? `message ${className}` : 'message'}>
        <p role="alert">{errorMessage}</p>
        <button type="button" onClick={onRetry}>Thử lại</button>
      </div>
    )
  }

  if (isEmpty) {
    return <p className={className || undefined} role="status">{emptyMessage}</p>
  }

  return children
}
