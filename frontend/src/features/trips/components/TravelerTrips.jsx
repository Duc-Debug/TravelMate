import { useState } from 'react'
import ItineraryEditor from '../../planner/components/ItineraryEditor.jsx'
import SavedTrips from './SavedTrips.jsx'

export default function TravelerTrips({ onSessionEnded }) {
  const [editing, setEditing] = useState(false)

  return editing ? <ItineraryEditor onBack={() => setEditing(false)} /> : (
    <SavedTrips onSessionEnded={onSessionEnded} onEditSample={() => setEditing(true)} />
  )
}
