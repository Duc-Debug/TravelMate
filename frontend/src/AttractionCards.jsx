const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

export default function AttractionCards({ attractions, renderAction, ordered = false }) {
  const List = ordered ? 'ol' : 'ul'
  return (
    <List className="cards">
      {attractions.map((attraction) => (
        <li className="card" key={attraction.id}>
          <span className="interest">{attraction.interest}</span>
          <h3>{attraction.name}</h3>
          <dl>
            <div><dt>Tham quan</dt><dd>{attraction.visitMinutes} phút</dd></div>
            <div><dt>Chi phí dự kiến</dt><dd>{currency.format(attraction.estimatedCostVnd)}</dd></div>
          </dl>
          {renderAction?.(attraction)}
        </li>
      ))}
    </List>
  )
}
