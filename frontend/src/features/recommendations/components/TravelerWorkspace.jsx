import { useState } from 'react'
import TravelerTrips from '../../trips/components/TravelerTrips.jsx'
import RankedAttractions from './RankedAttractions.jsx'
import '../styles/recommendations.css'

export default function TravelerWorkspace({ onSessionEnded }) {
  const [tab, setTab] = useState('trips')

  return (
    <>
      <nav className="rec-tabs" aria-label="Chức năng khách du lịch">
        <button
          type="button"
          className={`rec-tab ${tab === 'trips' ? 'rec-tab-active' : ''}`}
          aria-pressed={tab === 'trips'}
          onClick={() => setTab('trips')}
        >
          Chuyến đi của tôi
        </button>
        <button
          type="button"
          className={`rec-tab ${tab === 'recommendations' ? 'rec-tab-active' : ''}`}
          aria-pressed={tab === 'recommendations'}
          onClick={() => setTab('recommendations')}
        >
          Gợi ý điểm đến
        </button>
      </nav>
      {tab === 'trips' ? (
        <TravelerTrips onSessionEnded={onSessionEnded} />
      ) : (
        <RankedAttractions />
      )}
    </>
  )
}
