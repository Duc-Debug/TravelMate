import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import RenameForm from '../../../shared/ui/RenameForm.jsx'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getTrips, renameTrip } from '../api/tripsApi.js'

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeZone: 'UTC' })
const emptyTrips = []

export default function SavedTrips({ onSessionEnded }) {
  const { status, data: trips, retry } = useAsyncResource(getTrips, {
    initialData: emptyTrips,
    onUnauthorized: onSessionEnded,
  })

  return (
    <section className="catalog" aria-labelledby="trips-title">
      <div className="section-header">
        <div>
          <span className="badge">Kế hoạch cá nhân</span>
          <h1 id="trips-title">Chuyến đi của tôi</h1>
        </div>
        {status === 'ready' && (
          <span className="badge badge-neutral">{trips.length} chuyến đi</span>
        )}
      </div>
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
            <li className="card card-interactive" key={trip.id}>
              <div className="card-header">
                <span className="badge badge-success">Đã lưu</span>
              </div>
              <h2>{trip.title}</h2>
              <time dateTime={trip.date}>{dateFormat.format(new Date(trip.date))}</time>
              <p className="card-itinerary">{trip.itinerary}</p>
              <RenameForm
                label="Tên chuyến đi"
                value={trip.title}
                save={(name) => renameTrip(trip.id, name)}
                onSaved={retry}
                onSessionEnded={onSessionEnded}
              />
            </li>
          ))}
        </ul>
      </AsyncState>
    </section>
  )
}
