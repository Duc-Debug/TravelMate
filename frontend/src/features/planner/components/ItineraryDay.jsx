import { useState } from 'react'
import { formatDay, formatVnd } from '../model/itineraryWarnings.js'
import styles from './ItineraryEditor.module.css'

function MoveVisitControl({ destinationDates, onMove }) {
  const [destination, setDestination] = useState('')

  return (
    <div className={styles.moveVisit}>
      <label>
        Chuyển sang ngày
        <select value={destination} onChange={(event) => setDestination(event.target.value)}>
          <option value="">Chọn ngày đích</option>
          {destinationDates.map((date) => <option key={date} value={date}>{formatDay(date)}</option>)}
        </select>
      </label>
      <button className="btn-secondary" type="button" disabled={!destination} onClick={() => onMove(destination)}>
        Chuyển lượt
      </button>
    </div>
  )
}

export default function ItineraryDay({ day, attractions, tripDates, summary, violations, onChange, onAdd, onMoveToDay }) {
  const destinationDates = tripDates.filter((date) => date !== day.date)
  const dayWarning = violations.some((violation) => violation.date === day.date && violation.code === 'DAY_LIMIT')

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
    <section className={`glass-panel ${styles.day}`} aria-labelledby={`day-${day.date}`}
      aria-describedby={dayWarning ? `day-warning-${day.date}` : undefined}>
      <div className={styles.dayHeader}>
        <div>
          <h2 id={`day-${day.date}`}>{formatDay(day.date)}</h2>
          <p className={styles.muted}>Khung giờ {day.start}–{day.end}</p>
        </div>
        <button className="btn-secondary" type="button" disabled={attractions.length === 0}
          onClick={() => onAdd(day.date)}>
          Thêm điểm
        </button>
      </div>
      {dayWarning && <p className="alert alert-warning" id={`day-warning-${day.date}`}>
        Lịch trình vượt khung giờ của ngày.
      </p>}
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
            const attraction = attractions.find(({ id }) => id === visit.attractionId)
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
                      {attractions.map(({ id, name }) => <option key={id} value={id}>{name}</option>)}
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
                  {' · '}{hours ? `Mở cửa ${hours}` : 'Đóng cửa'} · {attraction.visitMinutes} phút · {formatVnd(attraction.feeVnd)}
                </p>
                {destinationDates.length > 0 && <MoveVisitControl destinationDates={destinationDates}
                  onMove={(destinationDate) => onMoveToDay(day.date, visit, destinationDate)} />}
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
