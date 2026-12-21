import { formatDay, formatVnd } from '../model/itineraryWarnings.js'
import { attractionNames, sampleFixture } from '../model/sampleItinerary.js'
import styles from './ItineraryEditor.module.css'

export default function ItineraryDay({ day, summary, violations, onChange, onAdd }) {
  function changeVisit(key, changes) {
    onChange(day.date, (visits) => visits.map((visit) =>
      visit.key === key ? { ...visit, ...changes } : visit))
  }

  function removeVisit(key) {
    onChange(day.date, (visits) => visits.filter((visit) => visit.key !== key))
  }

  function moveVisit(index, direction) {
    onChange(day.date, (visits) => {
      const reordered = [...visits]
      const [visit] = reordered.splice(index, 1)
      reordered.splice(index + direction, 0, visit)
      return reordered
    })
  }

  return (
    <section className={`glass-panel ${styles.day}`} aria-labelledby={`day-${day.date}`}>
      <div className={styles.dayHeader}>
        <div>
          <h2 id={`day-${day.date}`}>{formatDay(day.date)}</h2>
          <p className={styles.muted}>Khung giờ {day.start}–{day.end}</p>
        </div>
        <button className="btn-secondary" type="button" onClick={() => onAdd(day.date)}>
          Thêm điểm
        </button>
      </div>
      {summary && (
        <p className={styles.daySummary}>
          {summary.visitCount} lượt · Đi {summary.travelMinutes} phút · Chờ {summary.waitingMinutes} phút ·
          {' '}Tham quan {summary.visitMinutes} phút · Phí ngày {formatVnd(summary.totalCostVnd)}
        </p>
      )}
      {day.visits.length === 0 ? (
        <p className={styles.muted}>
          {day.emptyReason || 'Chưa có lượt tham quan.'}
        </p>
      ) : (
        <ol className={styles.visits}>
          {day.visits.map((visit, index) => {
            const attraction = sampleFixture.attractions.find(({ id }) => id === visit.attractionId)
            const hours = (attraction.openingWindowsByDate[day.date] ?? [])
              .map(([start, end]) => `${start}–${end}`).join(', ')
            const warningIds = violations.flatMap((violation, position) =>
              violation.date === day.date && violation.visit === index + 1 ? [`warning-${position}`] : [])

            return (
              <li key={visit.key} className={styles.visit} data-warning={warningIds.length > 0}>
                <div className={styles.visitFields} role="group" aria-label={`Lượt ${index + 1}`}
                  aria-describedby={warningIds.join(' ') || undefined}>
                  <label>
                    Điểm tham quan
                    <select value={visit.attractionId}
                      onChange={(event) => changeVisit(visit.key, { attractionId: event.target.value, end: undefined, legMinutes: undefined, waitMinutes: undefined })}>
                      {sampleFixture.attractions.map(({ id }) =>
                        <option key={id} value={id}>{attractionNames[id]}</option>)}
                    </select>
                  </label>
                  <label>
                    Giờ bắt đầu
                    <input type="time" required value={visit.start}
                      onChange={(event) => changeVisit(visit.key, { start: event.target.value, end: undefined, legMinutes: undefined, waitMinutes: undefined })} />
                  </label>
                </div>
                <p className={styles.muted}>
                  Lượt {index + 1}
                  {visit.end ? ` · ${visit.start}–${visit.end}` : ''}
                  {Number.isInteger(visit.legMinutes) ? ` · Đi ${visit.legMinutes} phút` : ''}
                  {Number.isInteger(visit.waitMinutes) && visit.waitMinutes > 0 ? ` · Chờ ${visit.waitMinutes} phút` : ''}
                  {' · '}Mở cửa {hours || 'Đóng cửa'} · {attraction.visitMinutes} phút · {formatVnd(attraction.feeVnd)}
                </p>
                <div className={styles.visitActions}>
                  <button type="button" className="btn-ghost" disabled={index === 0}
                    aria-label={`Đưa lượt ${index + 1} lên`} onClick={() => moveVisit(index, -1)}>
                    Lên
                  </button>
                  <button type="button" className="btn-ghost" disabled={index === day.visits.length - 1}
                    aria-label={`Đưa lượt ${index + 1} xuống`} onClick={() => moveVisit(index, 1)}>
                    Xuống
                  </button>
                  <button type="button" className="btn-ghost" aria-label={`Xóa lượt ${index + 1}`}
                    onClick={() => removeVisit(visit.key)}>
                    Xóa
                  </button>
                </div>
              </li>
            )
          })}
        </ol>
      )}
    </section>
  )
}
