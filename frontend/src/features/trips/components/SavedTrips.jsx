import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getTrips } from '../api/tripsApi.js'
import styles from './TripRequirements.module.css'

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeZone: 'UTC' })
const emptyTrips = []

function TripDate({ date }) {
  const value = new Date(date)
  if (Number.isNaN(value.getTime())) return <span>Ngày không hợp lệ</span>
  return <time dateTime={date}>{dateFormat.format(value)}</time>
}

export default function SavedTrips({ onSessionEnded, onOpenTrip, onCreateTrip }) {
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
      <div className={styles.actions}>
        <button className="btn-primary" type="button" onClick={onCreateTrip}>Tạo chuyến</button>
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
              <TripDate date={trip.date} />
              <p className="card-itinerary">{trip.itinerary}</p>
              {trip.editable ? (
                <button className="btn-secondary" type="button" onClick={() => onOpenTrip(trip.id)}>
                  Mở lịch trình
                </button>
              ) : <span className="badge badge-neutral">Chỉ có bản tóm tắt</span>}
            </li>
          ))}
        </ul>
      </AsyncState>
    </section>
  )
}
