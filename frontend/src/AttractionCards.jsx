import { Clock3, Wallet } from 'lucide-react'
import { formatCost, PlacePhoto } from './TripUi.jsx'

const interestTone = new Map([['Văn hóa', 'culture'], ['Ẩm thực', 'food']])

export default function AttractionCards({ attractions, renderAction, ordered = false }) {
  const List = ordered ? 'ol' : 'ul'
  return (
    <List className="cards">
      {attractions.map((attraction) => (
        <li className="card" key={attraction.id}>
          <PlacePhoto id={attraction.id} className="card-image" />
          <div className="card-body">
            <span className="interest" data-tone={interestTone.get(attraction.interest)}>{attraction.interest}</span>
            <h3>{attraction.name}</h3>
            <dl className="card-metrics">
              <div><Clock3 aria-hidden="true" /><dt>Tham quan</dt><dd>{attraction.visitMinutes} phút</dd></div>
              <div><Wallet aria-hidden="true" /><dt>Chi phí dự kiến</dt><dd>{formatCost(attraction.estimatedCostVnd)}</dd></div>
            </dl>
            {renderAction?.(attraction)}
          </div>
        </li>
      ))}
    </List>
  )
}
