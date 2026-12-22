import TravelerTrips from '../../trips/components/TravelerTrips.jsx'
import RankedAttractions from './RankedAttractions.jsx'
import '../styles/recommendations.css'

export default function TravelerWorkspace({ activeTab = 'trips', onSessionEnded }) {
  return (
    <>
      <div id="panel-trips" role="tabpanel" aria-labelledby="tab-trips" hidden={activeTab !== 'trips'}>
        <TravelerTrips onSessionEnded={onSessionEnded} />
      </div>
      <div
        id="panel-recommendations"
        role="tabpanel"
        aria-labelledby="tab-recommendations"
        hidden={activeTab !== 'recommendations'}
      >
        <RankedAttractions />
      </div>
    </>
  )
}
