import { useEffect, useRef } from 'react'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

export default function AttractionDetailPanel({ attraction, onClose }) {
  const closeButtonRef = useRef(null)

  useEffect(() => {
    if (!attraction) return undefined
    closeButtonRef.current?.focus()

    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        onClose()
      }
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => document.removeEventListener('keydown', handleKeyDown)
  }, [attraction, onClose])

  if (!attraction) return null

  return (
    <div
      className="rec-modal-backdrop"
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose()
        }
      }}
    >
      <div
        className="rec-modal-panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby="attraction-detail-title"
      >
        <div className="rec-modal-header">
          <div>
            <span className="badge">{attraction.city}</span>
            <h2 id="attraction-detail-title">{attraction.name}</h2>
          </div>
          <button
            ref={closeButtonRef}
            type="button"
            className="btn-ghost rec-close-btn"
            onClick={onClose}
            aria-label="Đóng chi tiết điểm tham quan"
          >
            Đóng
          </button>
        </div>

        <p className="rec-modal-description">{attraction.description}</p>

        <div className="rec-modal-tags">
          <span className="rec-meta-label">Sở thích khớp</span>
          <div className="rec-chip-row">
            {attraction.matchedInterests.length > 0 ? (
              attraction.matchedInterests.map((interest) => (
                <span key={interest} className="badge badge-success">{interest}</span>
              ))
            ) : (
              <span className="badge badge-neutral">Chưa khớp nhóm ưu tiên đã chọn</span>
            )}
          </div>
        </div>

        <dl className="rec-detail-grid">
          <div>
            <dt>Giờ mở cửa</dt>
            <dd className="tabular-nums">{attraction.openingHours}</dd>
          </div>
          <div>
            <dt>Thời lượng</dt>
            <dd className="tabular-nums">{attraction.visitMinutes} phút</dd>
          </div>
          <div>
            <dt>Chi phí dự kiến</dt>
            <dd className="tabular-nums">{currency.format(attraction.estimatedCostVnd)}</dd>
          </div>
          <div>
            <dt>Điểm ưu tiên</dt>
            <dd className="tabular-nums">{attraction.score}</dd>
          </div>
        </dl>
      </div>
    </div>
  )
}
