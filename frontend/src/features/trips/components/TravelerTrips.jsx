import { useCallback, useState } from 'react'
import { openItinerary } from '../../planner/api/itineraryApi.js'
import ItineraryEditor from '../../planner/components/ItineraryEditor.jsx'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import SavedTrips from './SavedTrips.jsx'
import TripRequirementsDetails from './TripRequirementsDetails.jsx'
import TripRequirementsForm from './TripRequirementsForm.jsx'
import TripRequirementsList from './TripRequirementsList.jsx'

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
  const [screen, setScreen] = useState({ name: 'list' })
  const goBack = () => setScreen({ name: 'list' })
  const showTrip = (id, justCreated = false) => setScreen({ name: 'details', id, justCreated })

  if (screen.name === 'itinerary') {
    return <SavedTripEditor key={screen.id} tripId={screen.id}
      onBack={screen.requirementId ? () => showTrip(screen.requirementId) : goBack} onSessionEnded={onSessionEnded} />
  }
  if (screen.name === 'create') {
    return <TripRequirementsForm onCancel={goBack} onSaved={id => showTrip(id, true)} onSessionEnded={onSessionEnded} />
  }
  if (screen.name === 'edit') {
    return <TripRequirementsForm key={screen.trip.id} initialTrip={screen.trip} onSessionEnded={onSessionEnded}
      onCancel={() => showTrip(screen.trip.id)}
      onSaved={(id, violations) => setScreen({ name: 'details', id, violations })} />
  }
  if (screen.name === 'details') {
    return <TripRequirementsDetails key={screen.id} id={screen.id} justCreated={screen.justCreated}
      violations={screen.violations} onBack={goBack} onSessionEnded={onSessionEnded}
      onEdit={(trip) => setScreen({ name: 'edit', trip })}
      onOpenItinerary={(id) => setScreen({ name: 'itinerary', id, requirementId: screen.id })} />
  }

  return (
    <>
      <SavedTrips onSessionEnded={onSessionEnded} onOpenTrip={(id) => setScreen({ name: 'itinerary', id })}
        onCreateTrip={() => setScreen({ name: 'create' })} />
      <TripRequirementsList onOpen={showTrip} onSessionEnded={onSessionEnded} />
    </>
  )
}
