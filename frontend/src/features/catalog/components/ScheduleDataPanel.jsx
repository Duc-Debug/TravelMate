import { useEffect, useState } from 'react'
import {
  createStartPoint,
  getOpeningHours,
  getClosures,
  setClosure,
  getTravelLegs,
  saveOpeningHours,
  saveTravelLegs,
} from '../api/catalogApi.js'
import styles from './Catalog.module.css'

const dayLabels = {
  MONDAY: 'Thứ Hai',
  TUESDAY: 'Thứ Ba',
  WEDNESDAY: 'Thứ Tư',
  THURSDAY: 'Thứ Năm',
  FRIDAY: 'Thứ Sáu',
  SATURDAY: 'Thứ Bảy',
  SUNDAY: 'Chủ Nhật',
}

function ClosureEditor({ attraction, onSessionEnded }) {
  const [dates, setDates] = useState(null)
  const [date, setDate] = useState('')
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState('')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    getClosures(attraction.id, controller.signal)
      .then(result => {
        if (!controller.signal.aborted) setDates(result)
      })
      .catch(error => {
        if (controller.signal.aborted) return
        if (error.status === 401) onSessionEnded()
        else setMessage(error.message)
      })
    return () => controller.abort()
  }, [attraction.id, attempt, onSessionEnded])

  async function update(value, closed) {
    if (saving || !value) return
    setSaving(true)
    try {
      setDates(await setClosure(attraction.id, value, closed))
      setMessage(closed ? 'Đã lưu ngày đóng cửa.' : 'Đã khôi phục giờ theo tuần.')
      setDate('')
    } catch (error) {
      if (error.status === 401) onSessionEnded()
      else setMessage(error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="glass-panel stack" onSubmit={event => {
      event.preventDefault()
      update(date, true)
    }}>
      <h3>Ngày đóng cửa riêng · {attraction.name}</h3>
      <p>Ngày này được ưu tiên hơn giờ mở cửa theo tuần. Lịch đã lưu sẽ hiển thị cảnh báo.</p>
      {dates ? (
        <>
          <div className="cluster">
            <label>Ngày đóng cửa
              <input type="date" required value={date} disabled={saving} onChange={event => setDate(event.target.value)} />
            </label>
            <button className="btn-primary" type="submit" disabled={saving || dates.includes(date)}>Thêm ngày nghỉ</button>
          </div>
          {dates.length === 0 && <p>Chưa có ngày nghỉ riêng.</p>}
          {dates.map(value => (
            <div className="cluster" key={value}>
              <time dateTime={value}>{value.split('-').reverse().join('/')}</time>
              <button type="button" className="btn-secondary" disabled={saving}
                aria-label={`Bỏ ngày nghỉ ${value}`} onClick={() => update(value, false)}>Bỏ ngày nghỉ</button>
            </div>
          ))}
        </>
      ) : message ? (
        <button type="button" onClick={() => { setMessage(''); setAttempt(attempt + 1) }}>Thử lại</button>
      ) : <p>Đang tải ngày nghỉ…</p>}
      <p role="status">{saving ? 'Đang lưu…' : message}</p>
    </form>
  )
}

export default function ScheduleDataPanel({ city, attractions, onSessionEnded }) {
  const [selectedAttractionId, setSelectedAttractionId] = useState('')
  const [days, setDays] = useState([])
  const [legsData, setLegsData] = useState(null)
  const [legInputs, setLegInputs] = useState({})
  const [newStartPoint, setNewStartPoint] = useState('')
  const [status, setStatus] = useState('idle')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const activeAttractionId = attractions.some((a) => a.id === selectedAttractionId)
    ? selectedAttractionId
    : attractions[0]?.id ?? ''

  useEffect(() => {
    if (!activeAttractionId) {
      setDays([])
      return
    }
    const controller = new AbortController()
    getOpeningHours(activeAttractionId, controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setDays(result)
      })
      .catch((failure) => {
        if (!controller.signal.aborted && failure.status === 401) onSessionEnded()
      })
    return () => controller.abort()
  }, [activeAttractionId, onSessionEnded])

  useEffect(() => {
    if (!city?.id) {
      setLegsData(null)
      return
    }
    const controller = new AbortController()
    getTravelLegs(city.id, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return
        setLegsData(result)
        const nextInputs = {}
        for (const leg of result.legs) {
          nextInputs[`${leg.fromKind}:${leg.fromId}->${leg.toAttractionId}`] = String(leg.minutes)
        }
        setLegInputs(nextInputs)
      })
      .catch((failure) => {
        if (!controller.signal.aborted && failure.status === 401) onSessionEnded()
      })
    return () => controller.abort()
  }, [city?.id, onSessionEnded])

  function updateDay(dayOfWeek, updater) {
    setDays((previous) => previous.map((day) => (day.dayOfWeek === dayOfWeek ? updater(day) : day)))
  }

  async function submitOpeningHours(event) {
    event.preventDefault()
    if (!activeAttractionId || status === 'saving') return
    setStatus('saving')
    setError('')
    setNotice('')
    try {
      const saved = await saveOpeningHours(activeAttractionId, days)
      setDays(saved)
      setNotice('Đã lưu khung giờ mở cửa và ngày nghỉ.')
    } catch (failure) {
      if (failure.status === 401) onSessionEnded()
      else setError(failure.message)
    } finally {
      setStatus('idle')
    }
  }

  async function addStartPoint(event) {
    event.preventDefault()
    if (!city?.id || !newStartPoint.trim() || status === 'saving') return
    setStatus('saving')
    setError('')
    setNotice('')
    try {
      await createStartPoint(city.id, newStartPoint.trim())
      setNewStartPoint('')
      const refreshed = await getTravelLegs(city.id)
      setLegsData(refreshed)
      setNotice('Đã thêm điểm xuất phát.')
    } catch (failure) {
      if (failure.status === 401) onSessionEnded()
      else setError(failure.message)
    } finally {
      setStatus('idle')
    }
  }

  async function submitTravelLegs(event) {
    event.preventDefault()
    if (!city?.id || status === 'saving') return
    setStatus('saving')
    setError('')
    setNotice('')
    try {
      const legs = []
      for (const [key, rawValue] of Object.entries(legInputs)) {
        const trimmed = rawValue.trim()
        if (trimmed === '') continue
        const [fromPart, toAttractionId] = key.split('->')
        const [fromKind, fromId] = fromPart.split(':')
        legs.push({ fromKind, fromId, toAttractionId, minutes: Number(trimmed) })
      }
      const saved = await saveTravelLegs(city.id, legs)
      setLegsData(saved)
      setNotice('Đã lưu thời gian di chuyển theo chiều.')
    } catch (failure) {
      if (failure.status === 401) onSessionEnded()
      else setError(failure.message)
    } finally {
      setStatus('idle')
    }
  }

  if (!city) return null

  const sources = [
    ...(legsData?.startPoints ?? []).map((point) => ({
      kind: 'START_POINT',
      id: point.id,
      label: `Xuất phát: ${point.name}`,
    })),
    ...(legsData?.attractions ?? []).map((item) => ({
      kind: 'ATTRACTION',
      id: item.id,
      label: item.name,
    })),
  ]

  return (
    <section className="catalog stack-lg" aria-labelledby="schedule-data-title">
      <div className="catalog-header">
        <div>
          <span className="badge">Dữ liệu lập lịch · {city.name}</span>
          <h2 id="schedule-data-title">Giờ mở cửa và chặng di chuyển</h2>
          <p>Khai báo khung giờ mở cửa theo thứ, ngày nghỉ và thời gian di chuyển có hướng.</p>
        </div>
      </div>

      {notice && <p className="alert alert-success" role="status">{notice}</p>}
      {error && <p className="alert alert-danger" role="alert">{error}</p>}

      {attractions.length > 0 && (
        <form className="glass-panel stack" onSubmit={submitOpeningHours}>
          <div className="section-header">
            <div>
              <h3>Khung mở cửa theo điểm tham quan</h3>
              <p>Hỗ trợ nhiều khung giờ mỗi ngày hoặc đánh dấu nghỉ cả ngày.</p>
            </div>
            <label className="filter">
              Điểm tham quan
              <select
                value={activeAttractionId}
                onChange={(event) => setSelectedAttractionId(event.target.value)}
              >
                {attractions.map((item) => (
                  <option key={item.id} value={item.id}>{item.name}</option>
                ))}
              </select>
            </label>
          </div>

          <div className="stack-sm">
            {days.map((day) => (
              <div key={day.dayOfWeek} className={`surface-subtle ${styles.scheduleDayRow}`}>
                <div className={styles.scheduleDayHead}>
                  <div className="cluster">
                    <strong>{dayLabels[day.dayOfWeek] ?? day.dayOfWeek}</strong>
                    {day.closed ? (
                      <span className="badge badge-neutral">Nghỉ cả ngày</span>
                    ) : day.windows.length > 0 ? (
                      <span className="badge badge-success">{day.windows.length} khung mở</span>
                    ) : (
                      <span className="badge badge-warning">Chưa khai báo</span>
                    )}
                  </div>
                  <div className="cluster">
                    <label className="checkbox-pill">
                      <input
                        type="checkbox"
                        checked={day.closed}
                        onChange={(event) =>
                          updateDay(day.dayOfWeek, (current) => ({
                            ...current,
                            closed: event.target.checked,
                            windows: event.target.checked ? [] : current.windows,
                          }))
                        }
                      />
                      Nghỉ cả ngày
                    </label>
                    {!day.closed && (
                      <button
                        type="button"
                        className="btn-secondary btn-sm"
                        onClick={() =>
                          updateDay(day.dayOfWeek, (current) => ({
                            ...current,
                            windows: [...current.windows, { openTime: '08:00', closeTime: '17:00' }],
                          }))
                        }
                      >
                        + Khung giờ
                      </button>
                    )}
                  </div>
                </div>

                {!day.closed && day.windows.length > 0 && (
                  <div className={styles.scheduleWindows}>
                    {day.windows.map((window, index) => (
                      <span key={index} className={styles.windowChip}>
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek]} mở ${index + 1}`}
                          value={window.openTime}
                          onChange={(event) =>
                            updateDay(day.dayOfWeek, (current) => ({
                              ...current,
                              windows: current.windows.map((w, i) =>
                                i === index ? { ...w, openTime: event.target.value } : w
                              ),
                            }))
                          }
                        />
                        <span>–</span>
                        <input
                          type="time"
                          aria-label={`${dayLabels[day.dayOfWeek]} đóng ${index + 1}`}
                          value={window.closeTime}
                          onChange={(event) =>
                            updateDay(day.dayOfWeek, (current) => ({
                              ...current,
                              windows: current.windows.map((w, i) =>
                                i === index ? { ...w, closeTime: event.target.value } : w
                              ),
                            }))
                          }
                        />
                        <button
                          type="button"
                          className="btn-ghost btn-sm"
                          onClick={() =>
                            updateDay(day.dayOfWeek, (current) => ({
                              ...current,
                              windows: current.windows.filter((_, i) => i !== index),
                            }))
                          }
                        >
                          Xóa
                        </button>
                      </span>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>

          <div className="panel-footer">
            <span className="field-hint">Các khung giờ trong cùng ngày không được chồng lên nhau.</span>
            <button type="submit" className="btn-primary" disabled={status === 'saving'}>
              {status === 'saving' ? 'Đang lưu…' : 'Lưu giờ mở cửa'}
            </button>
          </div>
        </form>
      )}

      {activeAttractionId && (
        <ClosureEditor key={activeAttractionId} attraction={attractions.find(item => item.id === activeAttractionId)}
          onSessionEnded={onSessionEnded} />
      )}

      <div className="glass-panel stack">
        <div className="section-header">
          <div>
            <h3>Điểm xuất phát và chặng di chuyển</h3>
            <p>Khai báo số phút di chuyển theo từng chiều. Chặng để trống sẽ được đánh dấu thiếu.</p>
          </div>
        </div>

        {(legsData?.startPoints ?? []).length > 0 && (
          <div className="cluster">
            <span className="field-hint">Điểm xuất phát hiện có:</span>
            {legsData.startPoints.map((point) => (
              <span key={point.id} className="badge badge-neutral">{point.name}</span>
            ))}
          </div>
        )}

        <form className={styles.startPointForm} onSubmit={addStartPoint}>
          <label className={`filter ${styles.startPointField}`}>
            Thêm điểm xuất phát mới
            <input
              type="text"
              value={newStartPoint}
              onChange={(event) => setNewStartPoint(event.target.value)}
              placeholder="Ví dụ: Ga Đà Nẵng, Sân bay…"
            />
          </label>
          <button type="submit" className="btn-secondary" disabled={status === 'saving'}>
            Thêm điểm xuất phát
          </button>
        </form>

        {legsData && legsData.attractions.length > 0 && (
          <form className="stack" onSubmit={submitTravelLegs}>
            {legsData.missingLegs.length > 0 && (
              <p className="alert alert-warning" role="status">
                Còn {legsData.missingLegs.length} chặng chưa khai báo số phút (khác với chặng 0 phút).
              </p>
            )}
            <div className={styles.legGrid}>
              {sources.map((from) =>
                legsData.attractions
                  .filter((to) => !(from.kind === 'ATTRACTION' && from.id === to.id))
                  .map((to) => {
                    const key = `${from.kind}:${from.id}->${to.id}`
                    const rawValue = legInputs[key] ?? ''
                    const isConfigured = rawValue.trim() !== ''
                    return (
                      <label key={key} className={`surface-subtle ${styles.legCard}`}>
                        <span className={styles.legRoute}>
                          <span>{from.label} → {to.name}</span>
                          <span className={isConfigured ? 'badge badge-success' : 'badge badge-warning'}>
                            {isConfigured ? 'Đã nhập' : 'Thiếu'}
                          </span>
                        </span>
                        <span className={styles.legInputRow}>
                          <input
                            type="number"
                            min="0"
                            step="1"
                            className={styles.legInput}
                            placeholder="Chưa nhập"
                            value={rawValue}
                            onChange={(event) =>
                              setLegInputs((previous) => ({ ...previous, [key]: event.target.value }))
                            }
                          />
                          <span className={styles.legUnit}>phút</span>
                        </span>
                      </label>
                    )
                  })
              )}
            </div>
            <div className="panel-footer">
              <span className="field-hint">Nhập 0 nếu hai điểm nằm cạnh nhau; để trống nếu chưa có dữ liệu.</span>
              <button type="submit" className="btn-primary" disabled={status === 'saving'}>
                {status === 'saving' ? 'Đang lưu…' : 'Lưu chặng di chuyển'}
              </button>
            </div>
          </form>
        )}
      </div>
    </section>
  )
}
