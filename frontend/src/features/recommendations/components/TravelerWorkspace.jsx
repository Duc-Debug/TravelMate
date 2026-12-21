import { useState } from 'react'
import { Compass, Route } from 'lucide-react'
import OceanDock from '../../../components/ui/OceanDock'
import TravelerTrips from '../../trips/components/TravelerTrips.jsx'
import RankedAttractions from './RankedAttractions.jsx'
import '../styles/recommendations.css'

export default function TravelerWorkspace({ onSessionEnded }) {
  const [tab, setTab] = useState('trips')

  return (
    <>
      <div className="workspace-dock">
        <OceanDock mode="liquid" label="Chức năng khách du lịch">
          <button
            id="tab-trips"
            type="button"
            aria-pressed={tab === 'trips'}
            aria-controls="panel-trips"
            onClick={() => setTab('trips')}
          >
            <Route size={18} aria-hidden="true" />
            <span>Chuyến đi</span>
          </button>
          <button
            id="tab-recommendations"
            type="button"
            aria-pressed={tab === 'recommendations'}
            aria-controls="panel-recommendations"
            onClick={() => setTab('recommendations')}
          >
            <Compass size={18} aria-hidden="true" />
            <span>Khám phá</span>
          </button>
        </OceanDock>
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
