import { useEffect, useState } from 'react'
import {
  createStartPoint,
  getOpeningHours,
  getTravelLegs,
  saveOpeningHours,
  saveTravelLegs,
} from '../api/catalogApi.js'

const dayLabels = {
  MONDAY: 'Thứ Hai',
  TUESDAY: 'Thứ Ba',
  WEDNESDAY: 'Thứ Tư',
  THURSDAY: 'Thứ Năm',
  FRIDAY: 'Thứ Sáu',
  SATURDAY: 'Thứ Bảy',
  SUNDAY: 'Chủ Nhật',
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
    ...(legsData?.startPoints ?? []).map((point) => ({ kind: 'START_POINT', id: point.id, label: `Xuất phát: ${point.name}` })),
    ...(legsData?.attractions ?? []).map((item) => ({ kind: 'ATTRACTION', id: item.id, label: item.name })),
  ]

  return (
    <section className="catalog stack-lg" aria-labelledby="schedule-data-title">
      <div className="catalog-header">
        <div>
          <h2 id="schedule-data-title">Giờ mở cửa và chặng di chuyển</h2>
          <p>Khai báo khung giờ mở cửa theo thứ, ngày nghỉ và thời gian di chuyển có hướng cho {city.name}.</p>
        </div>
      </div>

      {notice && <p className="alert alert-success" role="status">{notice}</p>}
      {error && <p className="alert alert-danger" role="alert">{error}</p>}

      {attractions.length > 0 && (
        <form className="glass-panel stack" onSubmit={submitOpeningHours}>
          <div className="catalog-header">
            <h3>Khung mở cửa theo điểm tham quan</h3>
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
              <div key={day.dayOfWeek} className="cluster">
                <strong>{dayLabels[day.dayOfWeek] ?? day.dayOfWeek}</strong>
                <label className="cluster">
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
                  <>
                    {day.windows.map((window, index) => (
                      <span key={index} className="cluster">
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
                  </>
                )}
              </div>
            ))}
          </div>
          <div>
            <button type="submit" className="btn-primary" disabled={status === 'saving'}>
              Lưu giờ mở cửa
            </button>
          </div>
        </form>
      )}

      <div className="glass-panel stack">
        <h3>Điểm xuất phát và chặng di chuyển</h3>
        <form className="cluster" onSubmit={addStartPoint}>
          <label className="filter">
            Thêm điểm xuất phát mới
            <input
              type="text"
              value={newStartPoint}
              onChange={(event) => setNewStartPoint(event.target.value)}
              placeholder="Ví dụ: Ga Đà Nẵng"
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
            <div className="stack-sm">
              {sources.map((from) =>
                legsData.attractions
                  .filter((to) => !(from.kind === 'ATTRACTION' && from.id === to.id))
                  .map((to) => {
                    const key = `${from.kind}:${from.id}->${to.id}`
                    return (
                      <label key={key} className="cluster">
                        <span>{from.label} → {to.name} (phút)</span>
                        <input
                          type="number"
                          min="0"
                          step="1"
                          placeholder="Chưa nhập"
                          value={legInputs[key] ?? ''}
                          onChange={(event) =>
                            setLegInputs((previous) => ({ ...previous, [key]: event.target.value }))
                          }
                        />
                      </label>
                    )
                  })
              )}
            </div>
            <div>
              <button type="submit" className="btn-primary" disabled={status === 'saving'}>
                Lưu chặng di chuyển
              </button>
            </div>
          </form>
        )}
      </div>
    </section>
  )
}
