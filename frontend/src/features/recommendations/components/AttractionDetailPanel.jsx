import Dialog from '../../../components/ui/Dialog'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

export default function AttractionDetailPanel({ attraction, onClose }) {
  return (
    <Dialog
      open={Boolean(attraction)}
      onClose={onClose}
      title={attraction?.name ?? ''}
    >
      {attraction && (
        <div className="stack">
          <div>
            <span className="badge">{attraction.city}</span>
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
      )}
    </Dialog>
  )
}
