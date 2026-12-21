import { Clock3, MapPin, Wallet } from 'lucide-react'

const photos = {
  beach: '/images/my-khe.webp',
  museum: '/images/da-nang-museum.webp',
  market: '/images/con-market.webp',
}

const currency = new Intl.NumberFormat('vi-VN', {
  style: 'currency', currency: 'VND', currencyDisplay: 'narrowSymbol',
})

export function formatCost(cost) {
  return currency.format(cost)
}

export function PlacePhoto({ id, className = '' }) {
  const photo = Object.hasOwn(photos, id) ? photos[id] : null
  return photo
    ? <img className={`place-photo ${className}`} src={photo} alt="" loading="lazy" />
    : <span className={`place-photo place-photo-placeholder ${className}`} aria-hidden="true"><MapPin /></span>
}

export function PageBanner({ id, title, description, icon: Icon, children }) {
  return (
    <header className="page-banner">
      <div>
        <h1 id={id}>{title}</h1>
        <p>{description}</p>
      </div>
      <div className="banner-tools">
        {children}
        <span className="banner-icon" aria-hidden="true"><Icon /></span>
      </div>
    </header>
  )
}

export function TripTotals({ visits }) {
  const minutes = visits.reduce((sum, visit) => sum + visit.visitMinutes, 0)
  const cost = visits.reduce((sum, visit) => sum + visit.estimatedCostVnd, 0)
  return (
    <dl className="trip-totals">
      <div><MapPin aria-hidden="true" /><dt>Điểm dừng</dt><dd>{visits.length} điểm</dd></div>
      <div><Clock3 aria-hidden="true" /><dt>Thời lượng</dt><dd>{minutes} phút</dd></div>
      <div><Wallet aria-hidden="true" /><dt>Chi phí</dt><dd>{formatCost(cost)}</dd></div>
    </dl>
  )
}
