import { useEffect, useMemo, useRef, useState } from 'react'
import { confirmItinerary, generateItinerary, replaceItinerary, saveItinerary } from '../api/itineraryApi.js'
import { useItineraryCheck } from '../hooks/useItineraryCheck.js'
import { summarizeItinerary } from '../model/itinerarySummary.js'
import { moveDraftVisit } from '../model/moveDraftVisit.js'
import { describeViolation, formatDay, formatVnd } from '../model/itineraryWarnings.js'
import { createPreview, PreviewError } from '../model/itineraryPreview.js'
import ItineraryPreview from './ItineraryPreview.jsx'
import ItineraryDay from './ItineraryDay.jsx'
import ItinerarySummary from './ItinerarySummary.jsx'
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

function parseBudgetInput(value) {
  if (value.trim() === '') return null
  const parsed = Number(value)
  return Number.isSafeInteger(parsed) && parsed >= 0 ? parsed : null
}

export default function ItineraryEditor({ itinerary, requirementId, lookupFailed, onBack, onSessionEnded }) {
  const [days, setDays] = useState(() => {
    const planByDate = new Map(itinerary.plan.map((day) => [day.date, day.visits]))
    return itinerary.days.map((day) => ({
      ...day,
      visits: (planByDate.get(day.date) ?? []).map((visit, index) => ({
        ...visit, key: `${day.date}-${index}`,
      })),
    }))
  })
  const [savedDays, setSavedDays] = useState(days)
  const [revision, setRevision] = useState(itinerary.revision)
  const [budgetInput, setBudgetInput] = useState(String(itinerary.budgetVnd))
  const [lastValidBudget, setLastValidBudget] = useState(itinerary.budgetVnd)
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState('')
  const [moveNotice, setMoveNotice] = useState('')
  const [stale, setStale] = useState(false)
  const [generateState, setGenerateState] = useState({ pending: false, error: null })
  const [confirmed, setConfirmed] = useState(() => itinerary.status === 'CONFIRMED')
  const [preview, setPreview] = useState(null)
  const generation = useRef(null)
  const generateButton = useRef(null)
  const nextVisit = useRef(0)
  const title = useRef(null)
  const result = useItineraryCheck(itinerary.tripId, revision, days, onSessionEnded)
  const budgetInvalid = parseBudgetInput(budgetInput) === null
  const summary = useMemo(() => summarizeItinerary({
    trip: { budgetVnd: lastValidBudget },
    attractions: itinerary.attractions,
    travelLegs: itinerary.travelLegs,
  }, days), [itinerary, lastValidBudget, days])
  const violations = result.violations ?? []
  const totalVisits = days.reduce((sum, day) => sum + day.visits.length, 0)
  const canConfirm = totalVisits > 0 && result.status === 'ready' && violations.length === 0
  const attractionNames = Object.fromEntries(itinerary.attractions.map(({ id, name }) => [id, name]))

  useEffect(() => { title.current.focus() }, [])

  useEffect(() => () => generation.current?.abort(), [])

  function closePreview(message) {
    setPreview(null)
    setSaveError('')
    setMoveNotice(message)
    requestAnimationFrame(() => generateButton.current?.focus())
  }

  function handleBudgetChange(event) {
    const nextValue = event.target.value
    setBudgetInput(nextValue)
    const nextBudget = parseBudgetInput(nextValue)
    if (nextBudget !== null) setLastValidBudget(nextBudget)
  }

  function changeDay(date, update) {
    setConfirmed(false)
    setSaveError('')
    setMoveNotice('')
    setDays((current) => current.map((day) =>
      day.date === date ? { ...day, emptyReason: undefined, visits: update(day.visits) } : day))
  }

  function moveToDay(sourceDate, visit, destinationDate) {
    setConfirmed(false)
    setSaveError('')
    setDays((current) => moveDraftVisit(current, sourceDate, visit.key, destinationDate))
    setMoveNotice(`Đã chuyển ${attractionNames[visit.attractionId]} sang ${formatDay(destinationDate)}.`)
  }

  function addVisit(date) {
    const key = ++nextVisit.current
    changeDay(date, (visits) => [
      ...visits, { key, attractionId: itinerary.attractions[0].id, start: '' },
    ])
  }

  async function handleGenerate() {
    setGenerateState({ pending: true, error: null })
    setSaveError('')
    setMoveNotice('')
    if (requirementId) {
      const controller = new AbortController()
      generation.current = controller
      try {
        const candidate = await createPreview(itinerary, revision, controller.signal)
        setPreview(candidate)
        setGenerateState({ pending: false, error: null })
      } catch (error) {
        if (controller.signal.aborted) return
        if (error.status === 401) return onSessionEnded()
        if (error.status === 409) setStale(true)
        const reason = error.status || error instanceof PreviewError
          ? error.message : 'Không thể tạo phương án. Vui lòng thử lại.'
        setGenerateState({ pending: false, error: reason + ' Bản nháp được giữ nguyên.' })
      }
      return
    }
    try {
      const fixture = {
        trip: {
          startPointId: itinerary.days[0]?.startPointId,
          budgetVnd: lastValidBudget,
          days: itinerary.days.map(({ date, start, end, startPointId }) => ({
            date, start, end, startPointId,
          })),
        },
        attractions: itinerary.attractions,
        travelLegs: itinerary.travelLegs,
      }
      const rankedIds = itinerary.attractions
        .filter((item) => item.active)
        .map((item) => item.id)
      const generated = await generateItinerary(fixture, rankedIds)
      setConfirmed(false)
      setDays(generated.days.map((day) => {
        const templateDay = itinerary.days.find((d) => d.date === day.date)
        return {
          ...templateDay,
          date: day.date,
          start: templateDay?.start ?? '08:00',
          end: templateDay?.end ?? '17:00',
          emptyReason: day.emptyReason,
          visits: day.visits.map((visit) => ({
            key: ++nextVisit.current,
            attractionId: visit.attractionId,
            start: visit.start.slice(0, 5),
            end: visit.end.slice(0, 5),
            legMinutes: visit.legMinutes,
            waitMinutes: visit.waitMinutes,
          })),
        }
      }))
      setGenerateState({ pending: false, error: null })
    } catch (error) {
      setGenerateState({
        pending: false,
        error: error?.message || 'Không thể sinh lịch trình. Vui lòng thử lại.',
      })
    }
  }

  async function save(candidate = days) {
    const replacing = candidate === preview
    if (saving || generateState.pending || stale || savedDays === candidate ||
        (!replacing && result.status === 'incomplete')) return
    setSaving(true)
    setSaveError('')
    try {
      const persist = replacing ? replaceItinerary : saveItinerary
      const response = await persist(itinerary.tripId, revision, candidate)
      setRevision(response.revision)
      setSavedDays(candidate)
      if (replacing) {
        setDays(candidate)
        setBudgetInput(String(itinerary.budgetVnd))
        setLastValidBudget(itinerary.budgetVnd)
        closePreview('Đã thay bản nháp theo yêu cầu đã lưu.')
      }
      setConfirmed(response.status === 'CONFIRMED')
    } catch (error) {
      if (error.status === 401) return onSessionEnded()
      if (replacing && (!error.status || error.status >= 500)) {
        setStale(true)
        setSaveError('Chưa rõ kết quả lưu. Vui lòng mở lại lịch để kiểm tra trước khi thử tiếp.')
        return
      }
      if (error.status === 409) setStale(true)
      setSaveError(error.message)
    } finally {
      setSaving(false)
    }
  }

  async function confirm() {
    if (saving || generateState.pending || stale || !canConfirm) return
    setSaving(true)
    setSaveError('')
    try {
      let currentRevision = revision
      if (savedDays !== days) {
        const saved = await saveItinerary(itinerary.tripId, currentRevision, days)
        currentRevision = saved.revision
        setRevision(currentRevision)
        setSavedDays(days)
      }
      const response = await confirmItinerary(itinerary.tripId, currentRevision)
      setRevision(response.revision)
      setConfirmed(response.status === 'CONFIRMED')
    } catch (error) {
      if (error.status === 401) return onSessionEnded()
      if (error.status === 409) setStale(true)
      setSaveError(error.message)
    } finally {
      setSaving(false)
    }
  }

  if (preview) {
    return <ItineraryPreview itinerary={itinerary} days={preview} saving={saving} stale={stale}
      error={saveError} onReplace={() => save(preview)}
      onCancel={() => closePreview(stale ? 'Vui lòng mở lại lịch để kiểm tra bản đã lưu.' : 'Đã hủy phương án mới. Bản nháp được giữ nguyên.')} />
  }

  return (
    <section className={styles.editor} aria-labelledby="itinerary-editor-title">
      <header className={styles.header}>
        <button className="btn-ghost" type="button" disabled={saving || generateState.pending}
          onClick={onBack}>← Chuyến đi của tôi</button>
        <h1 id="itinerary-editor-title" tabIndex={-1} ref={title}>Chỉnh lịch trình</h1>
        <p>{itinerary.title} · Ngân sách đã lưu {formatVnd(itinerary.budgetVnd)}</p>
      </header>
      <div className={styles.layout}>
        <aside className={styles.leftPanel} aria-label="Thông tin và lưu lịch trình">
          <div className={styles.budgetControl}>
            <label htmlFor="trip-budget-input">Thử ngân sách trong bảng tổng hợp (VND)</label>
            <input id="trip-budget-input" type="number" min="0" step="1" inputMode="numeric"
              value={budgetInput} aria-invalid={budgetInvalid}
              aria-describedby={budgetInvalid ? 'trip-budget-error' : 'trip-budget-hint'}
              onChange={handleBudgetChange} />
            <p id="trip-budget-hint" className={styles.muted}>Kiểm tra lịch và lưu bản nháp dùng ngân sách đã lưu.</p>
            {budgetInvalid && <span id="trip-budget-error" className={styles.fieldError} role="alert">
              Nhập ngân sách là số nguyên không âm.
            </span>}
          </div>
          <div className={styles.actions}>
            <button
              type="button"
              className="btn-primary btn-block"
              ref={generateButton}
              disabled={lookupFailed || generateState.pending || saving || stale || (requirementId && (confirmed || savedDays !== days))}
              onClick={handleGenerate}
            >
              {generateState.pending ? 'Đang sinh lịch…' : requirementId ? 'Tạo lại và xem trước' : 'Sinh lịch khả thi'}
            </button>
            <button
              className="btn-secondary btn-block"
              type="button"
              onClick={() => save()}
              disabled={saving || generateState.pending || stale || savedDays === days || result.status === 'incomplete'}
            >
              {saving ? 'Đang lưu…' : 'Lưu bản nháp'}
            </button>
            <button
              type="button"
              className="btn-secondary btn-block"
              disabled={!canConfirm || saving || generateState.pending || stale}
              onClick={confirm}
            >
              Xác nhận lịch
            </button>
          </div>
          {lookupFailed && <p role="alert">Không tải được yêu cầu chuyến. Hãy mở lại lịch để thử tạo phương án.</p>}
          {requirementId && savedDays !== days && <p role="status">Hãy lưu thay đổi trước khi tạo lại lịch.</p>}
          {requirementId && confirmed && <p>Hãy cập nhật yêu cầu chuyến để tạo lại lịch từ bản nháp.</p>}
          {generateState.error && (
            <p className="alert alert-danger" role="alert">{generateState.error}</p>
          )}
          {saveError && <p className="alert alert-danger" role="alert">{saveError}</p>}
          {savedDays === days && revision > itinerary.revision && !confirmed && (
            <p className="alert alert-success" role="status">Đã lưu bản nháp.</p>
          )}
          <div aria-live="polite">{moveNotice}</div>
          {totalVisits === 0 && (
            <p className="alert alert-warning" role="status">
              Lịch đang trống, không thể xác nhận lịch rỗng.
            </p>
          )}
          {confirmed && (
            <p className="alert alert-success" role="status">
              Đã xác nhận phương án lịch trình khả thi.
            </p>
          )}
        </aside>
        <fieldset className={styles.days} disabled={saving || generateState.pending}>
          {days.map((day, index) => <ItineraryDay key={day.date} day={day} summary={summary.days[index]} violations={violations}
            attractions={itinerary.attractions} tripDates={itinerary.days.map(({ date }) => date)}
            onChange={changeDay} onAdd={addVisit} onMoveToDay={moveToDay} />)}
        </fieldset>
        <div className={styles.sidebar}>
          <CheckResults result={result} violations={violations} attractionNames={attractionNames} />
          <ItinerarySummary summary={summary.trip} />
        </div>
      </div>
    </section>
  )
}
