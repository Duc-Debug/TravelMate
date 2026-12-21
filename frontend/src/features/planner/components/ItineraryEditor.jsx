import { useEffect, useRef, useState } from 'react'
import { saveItinerary } from '../api/itineraryApi.js'
import { useItineraryCheck } from '../hooks/useItineraryCheck.js'
import { describeViolation, formatDay, formatVnd } from '../model/itineraryWarnings.js'
import ItineraryDay from './ItineraryDay.jsx'
import styles from './ItineraryEditor.module.css'

function CheckResults({ result, violations, attractionNames }) {
  return (
    <aside className={`glass-panel ${styles.results}`} aria-labelledby="itinerary-check-title">
      <h2 id="itinerary-check-title">Kiểm tra lịch</h2>
      <div className={styles.resultBody} aria-live="polite" aria-atomic="true">
        {result.status === 'checking' && <p className="alert alert-info">Đang kiểm tra lịch…</p>}
        {result.status === 'incomplete' && <p className="alert alert-info">Nhập giờ bắt đầu cho các lượt tham quan.</p>}
        {result.status === 'empty' && <p className="alert alert-info">Thêm điểm tham quan để kiểm tra lịch.</p>}
        {result.status === 'error' && (
          <p className="alert alert-danger">{result.message ?? 'Không thể kiểm tra lịch. Vui lòng thử lại.'}</p>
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
      {result.status === 'error' && !result.message && (
        <button type="button" className="btn-secondary" onClick={result.retry}>Thử lại</button>
      )}
    </aside>
  )
}

export default function ItineraryEditor({ itinerary, onBack, onSessionEnded }) {
  const [days, setDays] = useState(() => {
    const planByDate = new Map(itinerary.plan.map((day) => [day.date, day.visits]))
    return itinerary.days.map((day) => ({
      ...day,
      visits: (planByDate.get(day.date) ?? []).map((visit, index) => ({
        ...visit, key: `saved-${index}`,
      })),
    }))
  })
  const [savedDays, setSavedDays] = useState(days)
  const [revision, setRevision] = useState(itinerary.revision)
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState('')
  const [stale, setStale] = useState(false)
  const nextVisit = useRef(0)
  const title = useRef(null)
  const result = useItineraryCheck(itinerary.tripId, revision, days, onSessionEnded)
  const violations = result.violations ?? []
  const attractionNames = Object.fromEntries(itinerary.attractions.map(({ id, name }) => [id, name]))

  useEffect(() => { title.current.focus() }, [])

  function changeDay(date, update) {
    setSaveError('')
    setDays((current) => current.map((day) =>
      day.date === date ? { ...day, visits: update(day.visits) } : day))
  }

  function addVisit(date) {
    const key = ++nextVisit.current
    changeDay(date, (visits) => [
      ...visits, { key, attractionId: itinerary.attractions[0].id, start: '' },
    ])
  }

  async function save() {
    if (saving || stale || savedDays === days || result.status === 'incomplete') return
    setSaving(true)
    setSaveError('')
    try {
      const response = await saveItinerary(itinerary.tripId, revision, days)
      setRevision(response.revision)
      setSavedDays(days)
    } catch (error) {
      if (error.status === 401) return onSessionEnded()
      if (error.status === 409) setStale(true)
      setSaveError(error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className={styles.editor} aria-labelledby="itinerary-editor-title">
      <header className={styles.header}>
        <button className="btn-ghost" type="button" disabled={saving} onClick={onBack}>← Chuyến đi của tôi</button>
        <h1 id="itinerary-editor-title" tabIndex={-1} ref={title}>Chỉnh lịch trình</h1>
        <p>{itinerary.title} · Ngân sách {formatVnd(itinerary.budgetVnd)}</p>
        <button className="btn-primary" type="button" onClick={save}
          disabled={saving || stale || savedDays === days || result.status === 'incomplete'}>
          {saving ? 'Đang lưu…' : 'Lưu bản nháp'}
        </button>
        {saveError && <p className="alert alert-danger" role="alert">{saveError}</p>}
        {savedDays === days && revision > itinerary.revision && (
          <p className="alert alert-success" role="status">Đã lưu bản nháp.</p>
        )}
      </header>
      <div className={styles.layout}>
        <fieldset className={styles.days} disabled={saving}>
          {days.map((day) => <ItineraryDay key={day.date} day={day} violations={violations}
            attractions={itinerary.attractions} onChange={changeDay} onAdd={addVisit} />)}
        </fieldset>
        <CheckResults result={result} violations={violations} attractionNames={attractionNames} />
      </div>
    </section>
  )
}
