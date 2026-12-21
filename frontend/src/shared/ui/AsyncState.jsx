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
    return (
      <div className={className ? `loading-state ${className}` : 'loading-state'} role="status">
        <span className="loading-dot" aria-hidden="true" />
        <span>{loadingMessage}</span>
      </div>
    )
  }

  if (status === 'error') {
    return (
      <div className={className ? `message ${className}` : 'message'}>
        <p className="alert alert-danger" role="alert">{errorMessage}</p>
        <button type="button" className="btn-primary" onClick={onRetry}>Thử lại</button>
      </div>
    )
  }

  if (isEmpty) {
    return <p className={className ? `empty-state ${className}` : 'empty-state'} role="status">{emptyMessage}</p>
  }

  return children
}
