import { useCallback } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { rankAttractions } from '../../recommendations/api/recommendationsApi.js'
import { getTripOptions, getTripRequirements } from '../api/tripRequirementsApi.js'
import { displayDate, moneyFormat } from '../model/requirementsDates.js'

function TripRecommendations({ trip, labels }) {
  const load = useCallback((signal) => rankAttractions({
    city: trip.cityName,
    budgetVnd: Math.min(trip.budgetVnd, 2147483647),
    preferences: Object.entries(trip.interests).map(([id, weight]) => ({ interest: labels.get(id) ?? id, weight })),
  }, { signal }), [trip, labels])
  const { status, data, retry } = useAsyncResource(load, { initialData: null })

  return (
    <section className="stack" aria-labelledby="trip-recommendations-title">
      <h2 id="trip-recommendations-title">Gợi ý theo yêu cầu chuyến</h2>
      <AsyncState status={status} isEmpty={data?.items.length === 0} loadingMessage="Đang cập nhật gợi ý…"
        errorMessage="Không tải được gợi ý." emptyMessage={data?.emptyReason} onRetry={retry}>
        <ul>{data?.items.map(item => <li key={item.id}>{item.name} · {moneyFormat.format(item.estimatedCostVnd)}</li>)}</ul>
      </AsyncState>
    </section>
  )
}

export default function TripRequirementsDetails({ id, onBack, onSessionEnded, justCreated,
  violations, onEdit, onOpenItinerary }) {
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
      {violations && <p className={`alert ${violations.length ? 'alert-warning' : 'alert-success'}`} role="status">
        {violations.length
          ? `Đã lưu thay đổi. Lịch có ${violations.length} cảnh báo. Mở lịch trình để xem chi tiết.`
          : 'Đã lưu thay đổi. Không phát hiện vi phạm.'}
      </p>}
      <AsyncState status={status} isEmpty={!data} loadingMessage="Đang mở yêu cầu chuyến…"
        errorMessage="Không mở được yêu cầu chuyến." emptyMessage="Không tìm thấy yêu cầu chuyến." onRetry={retry}>
        {data && (
          <div className="glass-panel stack">
            <div className="section-header">
              <button className="btn-secondary" type="button" onClick={() => onEdit(data.trip)}>Sửa yêu cầu</button>
              {data.trip.itineraryId && <button className="btn-primary" type="button"
                onClick={() => onOpenItinerary(data.trip.itineraryId)}>Mở lịch trình</button>}
            </div>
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
            <TripRecommendations trip={data.trip} labels={data.labels} />
            <section aria-labelledby="saved-trip-interests" className="stack">
              <h2 id="saved-trip-interests">Sở thích</h2>
              <ul>
                {Object.entries(data.trip.interests).map(([id, weight]) => (
                  <li key={id}>{data.labels.get(id) ?? id} · Trọng số {weight}</li>
                ))}
              </ul>
            </section>
          </div>
        )}
      </AsyncState>
    </section>
  )
}
