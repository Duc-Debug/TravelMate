import { useState } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { createTripRequirements, getTripOptions, updateTripRequirements } from '../api/tripRequirementsApi.js'
import { dateAt, dayCount, displayDate } from '../model/requirementsDates.js'
import { applyTripPrefill } from '../model/tripPrefill.js'
import TripPrefillPanel from './TripPrefillPanel.jsx'
import TripRequirementField from './TripRequirementField.jsx'
import styles from './TripRequirements.module.css'

const initialForm = { cityId: '', startDate: '', endDate: '', budgetVnd: '', days: [], interests: {} }
const emptyDay = { departurePointId: '', startTime: '', endTime: '' }
const dayPageSize = 7

function toNumber(value) {
  return value === '' ? null : Number(value)
}

export default function TripRequirementsForm({ initialTrip, onCancel, onSaved, onSessionEnded }) {
  const { data: options, status, retry } = useAsyncResource(getTripOptions, {
    initialData: null,
    onUnauthorized: onSessionEnded,
  })
  const [form, setForm] = useState(() => initialTrip ? {
    cityId: initialTrip.cityId,
    startDate: initialTrip.startDate,
    endDate: initialTrip.endDate,
    budgetVnd: String(initialTrip.budgetVnd),
    days: initialTrip.days,
    interests: initialTrip.interests,
  } : initialForm)
  const [dayLimit, setDayLimit] = useState(dayPageSize)
  const [error, setError] = useState(null)
  const [pending, setPending] = useState(false)
  const [removal, setRemoval] = useState(null)

  const fields = error?.fields ?? {}
  const city = options?.cities.find(item => item.id === form.cityId)
  const totalDays = dayCount(form.startDate, form.endDate)
  const shownDays = Math.min(dayLimit, totalDays || Math.max(1, form.days.length))
  const remainingDays = Math.max(0, totalDays - shownDays)
  const days = Array.from({ length: shownDays }, (_, index) => ({
    ...emptyDay,
    ...(initialTrip ? form.days.find(day => day.date === dateAt(form.startDate, index)) : form.days[index]),
    date: dateAt(form.startDate, index),
  }))

  function setField(field, value) {
    setForm(previous => ({ ...previous, [field]: value }))
  }

  function changeCity(cityId) {
    setForm(previous => ({
      ...previous,
      cityId,
      days: previous.days.map(day => ({ ...day, departurePointId: '' })),
    }))
  }

  function setDay(index, field, value) {
    setForm(previous => {
      const days = [...previous.days]
      const date = dateAt(previous.startDate, index)
      const existingIndex = initialTrip ? days.findIndex(day => day.date === date) : index
      const target = existingIndex < 0 ? days.length : existingIndex
      days[target] = { ...emptyDay, ...days[target], date, [field]: value }
      return { ...previous, days }
    })
  }

  function selectInterest(id, checked) {
    setForm(previous => {
      const interests = { ...previous.interests }
      if (checked) interests[id] = '1'
      else delete interests[id]
      return { ...previous, interests }
    })
  }

  function applyProposal(proposal) {
    setForm(previous => applyTripPrefill(previous, proposal, options))
    setError(null)
  }

  async function submit(event) {
    event.preventDefault()
    if (pending || removal || remainingDays > 0) return
    const requirements = {
      ...form,
      budgetVnd: toNumber(form.budgetVnd),
      days,
      interests: Object.fromEntries(Object.entries(form.interests).map(([id, weight]) => [id, toNumber(weight)])),
    }
    await save(requirements)
  }

  async function save(requirements, allowVisitRemoval = false) {
    setPending(true)
    setError(null)
    try {
      if (initialTrip) {
        const updated = await updateTripRequirements(initialTrip.id, initialTrip.itineraryRevision,
          requirements, allowVisitRemoval)
        onSaved(updated.trip.id, updated.violations)
      } else {
        const saved = await createTripRequirements(requirements)
        onSaved(saved.id)
      }
    } catch (failure) {
      if (failure.status === 401) onSessionEnded()
      else if (failure.code === 'VISITS_WOULD_BE_REMOVED') setRemoval({ requirements, message: failure.message })
      else {
        setRemoval(null)
        setError(failure)
      }
    } finally {
      setPending(false)
    }
  }

  return (
    <section className="catalog" aria-labelledby="trip-form-title">
      <div className="section-header">
        <h1 id="trip-form-title">{initialTrip ? 'Sửa yêu cầu chuyến' : 'Tạo chuyến'}</h1>
        <button className="btn-secondary" type="button" onClick={onCancel} disabled={pending}>Quay lại</button>
      </div>
      <AsyncState status={status} isEmpty={options?.cities.length === 0}
        loadingMessage="Đang tải điểm đến…" errorMessage="Không tải được điểm đến."
        emptyMessage="Chưa có điểm đến đang hoạt động." onRetry={retry}>
        {options && !initialTrip && <TripPrefillPanel options={options} onApply={applyProposal} onSessionEnded={onSessionEnded} disabled={pending} />}
        <form className="glass-panel stack" noValidate onSubmit={submit} aria-busy={pending}>
          {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
          {removal && (
            <div className="alert alert-warning">
              <p role="alert">{removal.message}</p>
              <div className={styles.actions}>
                <button className="btn-secondary" type="button" disabled={pending} onClick={onCancel}>Hủy thay đổi</button>
                <button className="btn-primary" type="button" disabled={pending}
                  onClick={() => save(removal.requirements, true)}>Xác nhận bỏ lượt và lưu</button>
              </div>
            </div>
          )}
          <fieldset className={styles.fields} disabled={pending || Boolean(removal)}>
            <legend>Thông tin chuyến</legend>
            <TripRequirementField label="Thành phố" error={fields.cityId}>
              <select value={form.cityId} disabled={Boolean(initialTrip)} onChange={event => changeCity(event.target.value)} required>
                <option value="">Chọn thành phố</option>
                {options?.cities.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
              </select>
            </TripRequirementField>
            <TripRequirementField label="Ngày bắt đầu" error={fields.startDate}>
              <input type="date" value={form.startDate} onChange={event => setField('startDate', event.target.value)} required />
            </TripRequirementField>
            <TripRequirementField label="Ngày kết thúc" error={fields.endDate}>
              <input type="date" value={form.endDate} onChange={event => setField('endDate', event.target.value)} required />
            </TripRequirementField>
            <TripRequirementField label="Ngân sách (VND)" error={fields.budgetVnd}>
              <input type="number" min="0" step="1" inputMode="numeric" value={form.budgetVnd}
                onChange={event => setField('budgetVnd', event.target.value)} required />
            </TripRequirementField>
          </fieldset>
          <section className="stack" aria-labelledby="trip-days-title">
            <h2 id="trip-days-title">Giờ và điểm xuất phát từng ngày</h2>
            {fields.days && <p className="field-error">{fields.days}</p>}
            {city && city.departurePoints.length === 0 && <p className="field-error">Thành phố này chưa có điểm xuất phát.</p>}
            {days.map((day, index) => (
              <fieldset key={day.date || index} className={styles.fields} disabled={pending || Boolean(removal)}>
                <legend>Ngày {index + 1}{day.date && ' · ' + displayDate(day.date)}</legend>
                {fields['days[' + index + '].date'] && <p className="field-error">{fields['days[' + index + '].date']}</p>}
                <TripRequirementField label="Điểm xuất phát" error={fields['days[' + index + '].departurePointId']}>
                  <select value={day.departurePointId} disabled={!city?.departurePoints.length}
                    onChange={event => setDay(index, 'departurePointId', event.target.value)} required>
                    <option value="">Chọn điểm xuất phát</option>
                    {city?.departurePoints.map(point => <option key={point.id} value={point.id}>{point.name}</option>)}
                  </select>
                </TripRequirementField>
                <TripRequirementField label="Giờ bắt đầu" error={fields['days[' + index + '].startTime']}>
                  <input type="time" value={day.startTime} onChange={event => setDay(index, 'startTime', event.target.value)} required />
                </TripRequirementField>
                <TripRequirementField label="Giờ kết thúc" error={fields['days[' + index + '].endTime']}>
                  <input type="time" value={day.endTime} onChange={event => setDay(index, 'endTime', event.target.value)} required />
                </TripRequirementField>
              </fieldset>
            ))}
            {remainingDays > 0 && <>
              <p role="status">Đã hiển thị {shownDays}/{totalDays} ngày. Nhập đủ thông tin các ngày trước khi lưu.</p>
              <button type="button" className="btn-secondary" disabled={pending || Boolean(removal)}
                onClick={() => setDayLimit(limit => limit + dayPageSize)}>Nhập thêm {Math.min(dayPageSize, remainingDays)} ngày</button>
            </>}
          </section>
          <fieldset className={styles.fields} disabled={pending || Boolean(removal)}>
            <legend>Sở thích</legend>
            {fields.interests && <p className="field-error">{fields.interests}</p>}
            {options?.interests.map(item => (
              <div className={styles.interest} key={item.id}>
                <label className={styles.checkbox}>
                  <input type="checkbox" checked={Object.hasOwn(form.interests, item.id)}
                    onChange={event => selectInterest(item.id, event.target.checked)} />
                  {item.name}
                </label>
                {Object.hasOwn(form.interests, item.id) && (
                  <TripRequirementField label={'Trọng số ' + item.name + ' (1–5)'} error={fields['interests.' + item.id]}>
                    <input type="number" min="1" max="5" step="1" inputMode="numeric" value={form.interests[item.id]}
                      onChange={event => setField('interests', { ...form.interests, [item.id]: event.target.value })} required />
                  </TripRequirementField>
                )}
              </div>
            ))}
          </fieldset>
          <div><button className="btn-primary" type="submit" disabled={pending || Boolean(removal) || remainingDays > 0}>
            {pending ? 'Đang lưu…' : initialTrip ? 'Lưu thay đổi' : 'Lưu chuyến'}
          </button></div>
        </form>
      </AsyncState>
    </section>
  )
}
