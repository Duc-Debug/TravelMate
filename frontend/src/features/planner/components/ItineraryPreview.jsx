import { useEffect, useRef } from 'react'
import { summarizeItinerary } from '../model/itinerarySummary.js'
import { formatDay, formatVnd } from '../model/itineraryWarnings.js'
import ItinerarySummary from './ItinerarySummary.jsx'
import styles from './ItineraryEditor.module.css'

export default function ItineraryPreview({ itinerary, days, saving, stale, error, onCancel, onReplace }) {
  const heading = useRef(null)
  useEffect(() => { heading.current.focus() }, [])
  const { attractions, travelLegs, budgetVnd } = itinerary
  const places = new Map(attractions.map(place => [place.id, place]))
  const summary = summarizeItinerary({ trip: { budgetVnd }, attractions, travelLegs }, days)

  return (
    <section className={styles.editor} aria-labelledby="preview-title" onKeyDown={(event) => {
      if (event.key === 'Escape' && !saving) onCancel()
    }}>
      <header className={styles.header}>
        <h1 id="preview-title" ref={heading} tabIndex={-1}>Bản xem trước</h1>
        <p>{itinerary.title} · Ngân sách đã lưu {formatVnd(budgetVnd)}</p>
        <p>Chỉ khi bạn chọn “Thay bản nháp”, lịch mới được lưu. Bạn vẫn có thể chỉnh sửa sau đó.</p>
      </header>
      <div className={styles.preview}>
        <div className={styles.days}>
          {days.map(day => (
            <section className={styles.leftPanel} key={day.date}>
              <h2>{formatDay(day.date)}</h2>
              {!day.visits.length && <p>Không có lượt tham quan.</p>}
              {day.visits.map(visit => {
                const place = places.get(visit.attractionId)
                return (
                  <div className={styles.daySummary} key={visit.key}>
                    <strong>{visit.start} – {visit.end} · {place.name}</strong>
                    <p>{formatVnd(place.feeVnd)} · Di chuyển {visit.legMinutes} phút · Chờ {visit.waitMinutes} phút</p>
                  </div>
                )
              })}
            </section>
          ))}
        </div>
        <div className={styles.sidebar}>
          <ItinerarySummary summary={summary.trip} />
          {error && <p role="alert" className="alert alert-danger">{error}</p>}
          <button type="button" className="btn-primary" disabled={saving || stale} onClick={onReplace}>
            {saving ? 'Đang lưu…' : 'Thay bản nháp'}
          </button>
          <button type="button" className="btn-secondary" disabled={saving} onClick={onCancel}>
            {stale ? 'Quay lại' : 'Hủy'}
          </button>
        </div>
      </div>
    </section>
  )
}
