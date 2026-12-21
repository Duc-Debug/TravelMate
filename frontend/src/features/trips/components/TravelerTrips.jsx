import { useCallback, useState } from 'react'
import { openItinerary } from '../../planner/api/itineraryApi.js'
import ItineraryEditor from '../../planner/components/ItineraryEditor.jsx'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import SavedTrips from './SavedTrips.jsx'

function SavedTripEditor({ tripId, onBack, onSessionEnded }) {
  const load = useCallback((signal) => openItinerary(tripId, signal), [tripId])
  const { status, data, retry } = useAsyncResource(load, { initialData: null, onUnauthorized: onSessionEnded })

  if (status === 'ready') {
    return <ItineraryEditor itinerary={data} onBack={onBack} onSessionEnded={onSessionEnded} />
  }

  return (
    <section className="catalog" aria-label="Lịch trình đã lưu">
      <button className="btn-ghost" type="button" onClick={onBack}>← Chuyến đi của tôi</button>
      <AsyncState status={status} loadingMessage="Đang mở lịch trình…"
        errorMessage="Không mở được lịch trình. Vui lòng thử lại." onRetry={retry} />
    </section>
  )
}

export default function TravelerTrips({ onSessionEnded }) {
  const [tripId, setTripId] = useState(null)

  return tripId === null ? <SavedTrips onSessionEnded={onSessionEnded} onOpenTrip={setTripId} /> : (
    <SavedTripEditor key={tripId} tripId={tripId} onBack={() => setTripId(null)} onSessionEnded={onSessionEnded} />
  )
}
