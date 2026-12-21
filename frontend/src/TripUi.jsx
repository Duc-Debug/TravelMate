import { MapPin } from 'lucide-react'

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
