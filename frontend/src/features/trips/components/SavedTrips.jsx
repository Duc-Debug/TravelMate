import { Calendar, CheckCircle2, FileEdit, FolderOpen, Plus } from 'lucide-react'
import { EmptyState, ErrorState, LoadingState } from '../../../components/feedback/StateFeedback.jsx'
import Button from '../../../components/ui/Button'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import { getTrips } from '../api/tripsApi.js'
import { describeTripStatus } from '../model/tripStatus.js'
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
        <div className="cluster">
          {status === 'ready' && (
            <span className="badge badge-neutral tabular-nums">{trips.length} chuyến đi</span>
          )}
          <Button variant="primary" onClick={onCreateTrip}>
            <Plus size={18} aria-hidden="true" />
            <span>Tạo chuyến</span>
          </Button>
        </div>
      </div>
      {status === 'loading' && (
        <LoadingState message="Đang tải chuyến đi…" className="session-message" />
      )}
      {status === 'error' && (
        <ErrorState
          message="Không tải được chuyến đi. Vui lòng thử lại."
          onRetry={retry}
          className="session-message"
        />
      )}
      {status === 'ready' && trips.length === 0 && (
        <EmptyState
          title="Chưa có chuyến đi đã lưu"
          message="Bắt đầu tạo yêu cầu chuyến đi đầu tiên để lập lịch tham quan."
          actionLabel="Tạo chuyến"
          onAction={onCreateTrip}
          className={styles.actions}
        />
      )}
      {status === 'ready' && trips.length > 0 && (
        <ul className="cards trip-cards">
          {trips.map((trip) => {
            const tripStatus = describeTripStatus(trip)
            const StatusIcon = tripStatus.kind === 'confirmed'
              ? CheckCircle2
              : tripStatus.kind === 'draft'
                ? FileEdit
                : Calendar
            return (
              <li className="card card-interactive" key={trip.id}>
                <div className="card-header">
                  <span className={tripStatus.badgeClass}>
                    <StatusIcon size={14} aria-hidden="true" />
                    <span>{tripStatus.label}</span>
                  </span>
                </div>
                <h2>{trip.title}</h2>
                <TripDate date={trip.date} />
                <p className="card-itinerary">{trip.itinerary}</p>
                {trip.editable ? (
                  <Button variant="secondary" size="sm" onClick={() => onOpenTrip(trip.id)}>
                    <FolderOpen size={16} aria-hidden="true" />
                    <span>Mở lịch trình</span>
                  </Button>
                ) : (
                  <span className="badge badge-neutral">
                    <Calendar size={14} aria-hidden="true" />
                    <span>Chỉ có bản tóm tắt</span>
                  </span>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
