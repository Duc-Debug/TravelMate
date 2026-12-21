import { useCallback, useState } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getAttractions } from '../api/catalogApi.js'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const emptyAttractions = []

export default function Catalog() {
  const { status, data: attractions, retry } = useAsyncResource(getAttractions, {
    initialData: emptyAttractions,
  })
  const [interest, setInterest] = useState('')

  const interests = [...new Set(attractions.map((attraction) => attraction.interest))]
  const visibleAttractions = interest
    ? attractions.filter((attraction) => attraction.interest === interest)
    : attractions

  const handleRetry = useCallback(() => {
    setInterest('')
    retry()
  }, [retry])

  return (
    <>
      <section className="intro" aria-labelledby="destination-title">
        <h1 id="destination-title">Khám phá Đà Nẵng</h1>
        <p>Xem các điểm tham quan theo sở thích, thời lượng và chi phí dự kiến.</p>
      </section>
      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
            <p>Dữ liệu mẫu dùng để chạy thử.</p>
          </div>
          {status === 'ready' && interests.length > 0 && (
            <label className="filter">
              Sở thích
              <select value={interest} onChange={(event) => setInterest(event.target.value)}>
                <option value="">Tất cả</option>
                {interests.map((item) => <option key={item} value={item}>{item}</option>)}
              </select>
            </label>
          )}
        </div>
        <AsyncState
          status={status}
          isEmpty={visibleAttractions.length === 0}
          loadingMessage="Đang tải danh mục…"
          errorMessage="Không tải được danh mục. Hãy kiểm tra backend rồi thử lại."
          emptyMessage="Chưa có điểm tham quan phù hợp."
          onRetry={handleRetry}
        >
          <ul className="cards">
            {visibleAttractions.map((attraction) => (
              <li className="card" key={attraction.id}>
                <span className="interest">{attraction.interest}</span>
                <h3>{attraction.name}</h3>
                <dl>
                  <div><dt>Tham quan</dt><dd>{attraction.visitMinutes} phút</dd></div>
                  <div><dt>Chi phí dự kiến</dt><dd>{currency.format(attraction.estimatedCostVnd)}</dd></div>
                </dl>
              </li>
            ))}
          </ul>
        </AsyncState>
      </section>
    </>
  )
}
