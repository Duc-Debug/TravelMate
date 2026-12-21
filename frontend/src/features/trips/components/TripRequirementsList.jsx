import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { listTripRequirements } from '../api/tripRequirementsApi.js'
import { displayDate, moneyFormat } from '../model/requirementsDates.js'

const empty = []

export default function TripRequirementsList({ onOpen, onSessionEnded }) {
  const { status, data: trips, retry } = useAsyncResource(listTripRequirements, {
    initialData: empty,
    onUnauthorized: onSessionEnded,
  })
  return (
    <section className="catalog" aria-labelledby="requirements-list-title">
      <h2 id="requirements-list-title">Yêu cầu chuyến đã lưu</h2>
      <AsyncState status={status} isEmpty={trips.length === 0}
        loadingMessage="Đang tải yêu cầu chuyến…" errorMessage="Không tải được yêu cầu chuyến."
        emptyMessage="Chưa có yêu cầu chuyến đã lưu." onRetry={retry}>
        <ul className="cards trip-cards">
          {trips.map(trip => (
            <li className="card stack" key={trip.id}>
              <h3>{trip.cityName}</h3>
              <p>{displayDate(trip.startDate)} – {displayDate(trip.endDate)}</p>
              <p>Ngân sách {moneyFormat.format(trip.budgetVnd)}</p>
              <div><button className="btn-secondary" type="button" onClick={() => onOpen(trip.id)}
                aria-label={'Mở yêu cầu chuyến ' + trip.cityName}>Mở yêu cầu</button></div>
            </li>
          ))}
        </ul>
      </AsyncState>
    </section>
  )
}
