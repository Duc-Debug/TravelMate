import { useCallback } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getTripOptions, getTripRequirements } from '../api/tripRequirementsApi.js'
import { displayDate, moneyFormat } from '../model/requirementsDates.js'

export default function TripRequirementsDetails({ id, onBack, onGenerate, onSessionEnded, justCreated }) {
  const fetchDetails = useCallback(async signal => {
    const [trip, options] = await Promise.all([
      getTripRequirements(id, signal),
      getTripOptions(signal).catch(error => {
        if (error.status === 401 || error.name === 'AbortError') throw error
        return { interests: [] }
      }),
    ])
    const labels = new Map(options.interests.map(interest => [interest.id, interest.name]))
    return { trip, labels }
  }, [id])
  const { status, data, retry } = useAsyncResource(fetchDetails, {
    initialData: null,
    onUnauthorized: onSessionEnded,
  })

  return (
    <section className="catalog" aria-labelledby="trip-details-title">
      <div className="section-header">
        <h1 id="trip-details-title">{data ? data.trip.cityName : 'Yêu cầu chuyến'}</h1>
        <button className="btn-secondary" type="button" onClick={onBack}>Quay lại</button>
      </div>
      {justCreated && <p className="alert alert-info" role="status">Đã lưu yêu cầu chuyến đi.</p>}
      <AsyncState status={status} isEmpty={!data} loadingMessage="Đang mở yêu cầu chuyến…"
        errorMessage="Không mở được yêu cầu chuyến." emptyMessage="Không tìm thấy yêu cầu chuyến." onRetry={retry}>
        {data && (
          <div className="glass-panel stack">
            <dl>
              <dt>Ngày đi</dt>
              <dd>{displayDate(data.trip.startDate)} – {displayDate(data.trip.endDate)}</dd>
              <dt>Ngân sách</dt>
              <dd>{moneyFormat.format(data.trip.budgetVnd)}</dd>
            </dl>
            <section aria-labelledby="saved-trip-days" className="stack">
              <h2 id="saved-trip-days">Điểm xuất phát và giờ từng ngày</h2>
              <ul>
                {data.trip.days.map(day => (
                  <li key={day.date}>
                    <strong>{displayDate(day.date)}</strong> · {day.departurePointName} · {day.startTime}–{day.endTime}
                  </li>
                ))}
              </ul>
            </section>
            <section aria-labelledby="saved-trip-interests" className="stack">
              <h2 id="saved-trip-interests">Sở thích</h2>
              <ul>
                {Object.entries(data.trip.interests).map(([id, weight]) => (
                  <li key={id}>{data.labels.get(id) ?? id} · Trọng số {weight}</li>
                ))}
              </ul>
            </section>
            <div><button type="button" className="btn-primary" onClick={onGenerate}>Sinh lịch trình</button></div>
          </div>
        )}
      </AsyncState>
    </section>
  )
}
