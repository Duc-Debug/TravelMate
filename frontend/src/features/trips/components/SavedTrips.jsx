import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getTrips } from '../api/tripsApi.js'

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeZone: 'UTC' })
const emptyTrips = []

export default function SavedTrips({ onSessionEnded }) {
  const { status, data: trips, retry } = useAsyncResource(getTrips, {
    initialData: emptyTrips,
    onUnauthorized: onSessionEnded,
  })

  return (
    <section className="catalog" aria-labelledby="trips-title">
      <h1 id="trips-title">Chuyến đi của tôi</h1>
      <AsyncState
        status={status}
        isEmpty={trips.length === 0}
        loadingMessage="Đang tải chuyến đi…"
        errorMessage="Không tải được chuyến đi. Vui lòng thử lại."
        emptyMessage="Chưa có chuyến đi đã lưu."
        onRetry={retry}
        className="session-message"
      >
        <ul className="cards trip-cards">
          {trips.map((trip) => (
            <li className="card" key={trip.id}>
              <h2>{trip.title}</h2>
              <time dateTime={trip.date}>{dateFormat.format(new Date(trip.date))}</time>
              <p>{trip.itinerary}</p>
            </li>
          ))}
        </ul>
      </AsyncState>
    </section>
  )
}
