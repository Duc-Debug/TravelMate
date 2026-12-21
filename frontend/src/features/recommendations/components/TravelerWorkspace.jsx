import { useState } from 'react'
import TravelerTrips from '../../trips/components/TravelerTrips.jsx'
import RankedAttractions from './RankedAttractions.jsx'
import '../styles/recommendations.css'

export default function TravelerWorkspace({ onSessionEnded }) {
  const [tab, setTab] = useState('trips')

  return (
    <>
      <div className="rec-tabs" role="tablist" aria-label="Chức năng khách du lịch">
        <button
          id="tab-trips"
          type="button"
          role="tab"
          aria-selected={tab === 'trips'}
          aria-controls="panel-trips"
          className={`rec-tab ${tab === 'trips' ? 'rec-tab-active' : ''}`}
          onClick={() => setTab('trips')}
        >
          Chuyến đi của tôi
        </button>
        <button
          id="tab-recommendations"
          type="button"
          role="tab"
          aria-selected={tab === 'recommendations'}
          aria-controls="panel-recommendations"
          className={`rec-tab ${tab === 'recommendations' ? 'rec-tab-active' : ''}`}
          onClick={() => setTab('recommendations')}
        >
          Gợi ý điểm đến
        </button>
      </div>
      <div id="panel-trips" role="tabpanel" aria-labelledby="tab-trips" hidden={tab !== 'trips'}>
        <TravelerTrips onSessionEnded={onSessionEnded} />
      </div>
      <div
        id="panel-recommendations"
        role="tabpanel"
        aria-labelledby="tab-recommendations"
        hidden={tab !== 'recommendations'}
      >
        <RankedAttractions />
      </div>
    </>
  )
}
