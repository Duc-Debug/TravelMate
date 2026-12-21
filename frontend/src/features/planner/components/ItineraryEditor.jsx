import { useEffect, useMemo, useRef, useState } from 'react'
import { useItineraryCheck } from '../hooks/useItineraryCheck.js'
import { summarizeItinerary } from '../model/itinerarySummary.js'
import { describeViolation, formatDay, formatVnd } from '../model/itineraryWarnings.js'
import { attractionNames, createSampleDays, sampleFixture } from '../model/sampleItinerary.js'
import ItineraryDay from './ItineraryDay.jsx'
import ItinerarySummary from './ItinerarySummary.jsx'
import styles from './ItineraryEditor.module.css'

function CheckResults({ result, violations }) {
  return (
    <aside className={`glass-panel ${styles.results}`} aria-labelledby="itinerary-check-title">
      <h2 id="itinerary-check-title">Kiểm tra lịch</h2>
      <div className={styles.resultBody} aria-live="polite" aria-atomic="true">
        {result.status === 'checking' && <p className="alert alert-info">Đang kiểm tra lịch…</p>}
        {result.status === 'incomplete' && <p className="alert alert-info">Nhập giờ bắt đầu cho các lượt tham quan.</p>}
        {result.status === 'empty' && <p className="alert alert-info">Thêm điểm tham quan để kiểm tra lịch.</p>}
        {result.status === 'error' && (
          <p className="alert alert-danger">Không thể kiểm tra lịch. Vui lòng thử lại.</p>
        )}
        {result.status === 'ready' && (violations.length === 0 ? (
          <p className="alert alert-success">Không phát hiện vi phạm.</p>
        ) : (
          <>
            <p className="alert alert-warning">{violations.length} cảnh báo cần xem lại</p>
            <ul className={styles.warnings}>
              {violations.map((violation, index) => (
                <li key={`${violation.code}-${violation.date}-${violation.visit}`} id={`warning-${index}`}>
                  <span className={styles.warningLocation}>
                    {violation.date ? formatDay(violation.date) : 'Toàn chuyến'}
                    {violation.visit && ` · Lượt ${violation.visit}`}
                  </span>
                  <span>{describeViolation(violation, attractionNames)}</span>
                </li>
              ))}
            </ul>
          </>
        ))}
      </div>
      {result.status === 'error' && (
        <button type="button" className="btn-secondary" onClick={result.retry}>Thử lại</button>
      )}
    </aside>
  )
}

function parseBudgetInput(value) {
  if (value.trim() === '') return null
  const parsed = Number(value)
  if (!Number.isInteger(parsed) || parsed < 0) return null
  return parsed
}

export default function ItineraryEditor({ onBack }) {
  const [days, setDays] = useState(createSampleDays)
  const [budgetInput, setBudgetInput] = useState(String(sampleFixture.trip.budgetVnd))
  const [lastValidBudget, setLastValidBudget] = useState(sampleFixture.trip.budgetVnd)
  const nextVisit = useRef(0)
  const title = useRef(null)

  const parsedBudget = parseBudgetInput(budgetInput)
  const budgetVnd = parsedBudget ?? lastValidBudget
  const budgetInvalid = parsedBudget === null

  const activeFixture = useMemo(() => ({
    ...sampleFixture,
    trip: { ...sampleFixture.trip, budgetVnd },
  }), [budgetVnd])

  const summary = useMemo(() => summarizeItinerary(activeFixture, days), [activeFixture, days])
  const result = useItineraryCheck(activeFixture, days)
  const violations = result.violations ?? []

  useEffect(() => { title.current.focus() }, [])

  function handleBudgetChange(event) {
    const nextValue = event.target.value
    setBudgetInput(nextValue)
    const nextBudget = parseBudgetInput(nextValue)
    if (nextBudget !== null) setLastValidBudget(nextBudget)
  }

  function changeDay(date, update) {
    setDays((current) => current.map((day) =>
      day.date === date ? { ...day, visits: update(day.visits) } : day))
  }

  function addVisit(date) {
    const key = ++nextVisit.current
    changeDay(date, (visits) => [
      ...visits, { key, attractionId: sampleFixture.attractions[0].id, start: '' },
    ])
  }

  return (
    <section className={styles.editor} aria-labelledby="itinerary-editor-title">
      <header className={styles.header}>
        <button className="btn-ghost" type="button" onClick={onBack}>← Chuyến đi của tôi</button>
        <h1 id="itinerary-editor-title" tabIndex={-1} ref={title}>Chỉnh lịch trình</h1>
        <p>Đà Nẵng · Lịch mẫu · Ngân sách {formatVnd(budgetVnd)}</p>
        <div className={styles.budgetControl}>
          <label htmlFor="trip-budget-input">Ngân sách toàn chuyến (VND)</label>
          <input
            id="trip-budget-input"
            type="number"
            min="0"
            step="1000"
            inputMode="numeric"
            value={budgetInput}
            aria-invalid={budgetInvalid}
            aria-describedby={budgetInvalid ? 'trip-budget-error' : undefined}
            onChange={handleBudgetChange}
          />
          {budgetInvalid && (
            <span id="trip-budget-error" className={styles.fieldError} role="alert">
              Nhập số nguyên không âm (ví dụ 100000 hoặc 70000).
            </span>
          )}
        </div>
        <p className={styles.muted}>Thay đổi trên màn hình này chỉ dùng để kiểm tra lịch mẫu.</p>
      </header>
      <div className={styles.layout}>
        <div className={styles.days}>
          {days.map((day, index) => (
            <ItineraryDay
              key={day.date}
              day={day}
              summary={summary.days[index]}
              violations={violations}
              onChange={changeDay}
              onAdd={addVisit}
            />
          ))}
        </div>
        <div className={styles.sidebar}>
          <ItinerarySummary summary={summary.trip} />
          <CheckResults result={result} violations={violations} />
        </div>
      </div>
    </section>
  )
}
