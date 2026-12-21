import { useState } from 'react'
import ItineraryEditor from '../../planner/components/ItineraryEditor.jsx'
import GeneratedItinerary from '../../planner/components/GeneratedItinerary.jsx'
import SavedTrips from './SavedTrips.jsx'
import TripRequirementsDetails from './TripRequirementsDetails.jsx'
import TripRequirementsForm from './TripRequirementsForm.jsx'
import TripRequirementsList from './TripRequirementsList.jsx'

export default function TravelerTrips({ onSessionEnded }) {
  const [screen, setScreen] = useState({ name: 'list' })
  const goBack = () => setScreen({ name: 'list' })
  const showTrip = (id, justCreated = false) => setScreen({ name: 'details', id, justCreated })

  if (screen.name === 'sample') {
    return <ItineraryEditor onBack={goBack} />
  }
  if (screen.name === 'create') {
    return <TripRequirementsForm onCancel={goBack} onSaved={id => showTrip(id, true)} onSessionEnded={onSessionEnded} />
  }
  if (screen.name === 'details') {
    return <TripRequirementsDetails key={screen.id} id={screen.id} justCreated={screen.justCreated}
      onGenerate={() => setScreen({ name: 'generation', id: screen.id })}
      onBack={goBack} onSessionEnded={onSessionEnded} />
  }
  if (screen.name === 'generation') {
    return <GeneratedItinerary key={screen.id} tripId={screen.id}
      onBack={() => showTrip(screen.id)} onSessionEnded={onSessionEnded} />
  }

  return (
    <>
      <SavedTrips onSessionEnded={onSessionEnded} onEditSample={() => setScreen({ name: 'sample' })}
        onCreateTrip={() => setScreen({ name: 'create' })} />
      <TripRequirementsList onOpen={showTrip} onSessionEnded={onSessionEnded} />
    </>
  )
}
