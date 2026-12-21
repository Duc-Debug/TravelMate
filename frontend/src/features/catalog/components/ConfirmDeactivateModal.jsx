import { useEffect } from 'react'
import styles from './Catalog.module.css'

export default function ConfirmDeactivateModal({ target, pending, error, onConfirm, onCancel }) {
  const isCity = target.resource === 'cities'

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !pending) {
        onCancel()
      }
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [pending, onCancel])

  return (
    <div
      className={styles.modalBackdrop}
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget && !pending) onCancel()
      }}
    >
      <section
        className={`glass-panel ${styles.modalDialog}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-deactivate-title"
      >
        <div className={styles.modalHeader}>
          <div>
            <span className="badge badge-warning">Xác nhận thao tác</span>
            <h2 id="confirm-deactivate-title">
              Ngừng sử dụng {isCity ? 'thành phố' : 'điểm tham quan'}?
            </h2>
          </div>
          <button
            type="button"
            className="btn-ghost btn-sm"
            disabled={pending}
            onClick={onCancel}
            aria-label="Đóng hộp thoại"
          >
            Đóng
          </button>
        </div>

        <div className="stack">
          <p className="alert alert-warning">
            <strong>{target.item.name}</strong> sẽ được ẩn khỏi danh mục lập lịch mới. Các chuyến đi
            đã lưu trước đó vẫn được giữ nguyên.
          </p>
          {error?.message && (
            <p className="alert alert-danger" role="alert">
              {error.message}
            </p>
          )}
          <div className={styles.modalActions}>
            <button type="button" className="btn-ghost" disabled={pending} onClick={onCancel}>
              Hủy
            </button>
            <button
              type="button"
              className="btn-danger"
              disabled={pending}
              onClick={onConfirm}
            >
              {pending ? 'Đang xử lý…' : 'Xác nhận ngừng sử dụng'}
            </button>
          </div>
        </div>
      </section>
    </div>
  )
}
