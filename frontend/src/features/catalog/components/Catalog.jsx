import { useCallback, useState } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import RenameForm from '../../../shared/ui/RenameForm.jsx'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getAttractions, renameAttraction } from '../api/catalogApi.js'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const emptyAttractions = []

export default function Catalog({ onSessionEnded }) {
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
        <span className="badge intro-eyebrow">Đà Nẵng · Danh mục điểm đến</span>
        <h1 id="destination-title">Khám phá Đà Nẵng</h1>
        <p>Xem các điểm tham quan theo sở thích, thời lượng và chi phí dự kiến.</p>
      </section>
      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
            <p>Tên điểm mẫu được giữ đến khi máy chủ khởi động lại.</p>
          </div>
          {status === 'ready' && (
            <span className="badge badge-neutral">
              {visibleAttractions.length} / {attractions.length} điểm
            </span>
          )}
        </div>
        {status === 'ready' && interests.length > 0 && (
          <div className="toolbar-glass">
            <div className="toolbar-filter">
              <label htmlFor="interest-filter">Sở thích</label>
              <select
                id="interest-filter"
                value={interest}
                onChange={(event) => setInterest(event.target.value)}
              >
                <option value="">Tất cả</option>
                {interests.map((item) => <option key={item} value={item}>{item}</option>)}
              </select>
            </div>
            {interest && (
              <button
                type="button"
                className="btn-ghost btn-sm"
                onClick={() => setInterest('')}
              >
                Xóa bộ lọc
              </button>
            )}
          </div>
        )}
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
              <li className="card card-interactive" key={attraction.id}>
                <div className="card-header">
                  <span className="interest">{attraction.interest}</span>
                </div>
                <h3>{attraction.name}</h3>
                <dl>
                  <div><dt>Tham quan</dt><dd>{attraction.visitMinutes} phút</dd></div>
                  <div><dt>Chi phí dự kiến</dt><dd>{currency.format(attraction.estimatedCostVnd)}</dd></div>
                </dl>
                <RenameForm
                  label="Tên điểm tham quan"
                  value={attraction.name}
                  save={(name) => renameAttraction(attraction.id, name)}
                  onSaved={retry}
                  onSessionEnded={onSessionEnded}
                />
              </li>
            ))}
          </ul>
        </AsyncState>
      </section>
    </>
  )
}
