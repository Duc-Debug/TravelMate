import { useCallback, useEffect, useState } from 'react'
import { rankAttractions } from '../api/recommendationsApi.js'
import AttractionDetailPanel from './AttractionDetailPanel.jsx'
import PreferenceControls from './PreferenceControls.jsx'
import '../styles/recommendations.css'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const DEFAULT_WEIGHTS = { 'Biển': 5, 'Văn hóa': 3 }

export default function RankedAttractions() {
  const [city, setCity] = useState('Đà Nẵng')
  const [budgetVnd, setBudgetVnd] = useState('100000')
  const [weights, setWeights] = useState(DEFAULT_WEIGHTS)
  const [status, setStatus] = useState('loading')
  const [items, setItems] = useState([])
  const [emptyReason, setEmptyReason] = useState(null)
  const [error, setError] = useState(null)
  const [selectedAttraction, setSelectedAttraction] = useState(null)

  const fetchRankings = useCallback(async (nextCity, nextBudget, nextWeights, signal) => {
    const preferences = Object.entries(nextWeights).map(([interest, weight]) => ({
      interest,
      weight,
    }))
    const parsedBudget = nextBudget === '' ? null : Number(nextBudget)

    setStatus('loading')
    setError(null)
    try {
      const result = await rankAttractions(
        {
          city: nextCity.trim() || null,
          budgetVnd: Number.isNaN(parsedBudget) ? null : parsedBudget,
          preferences,
        },
        { signal },
      )
      setItems(result.items)
      setEmptyReason(result.emptyReason)
      setStatus('ready')
    } catch (failure) {
      if (failure.name === 'AbortError') return
      setError(failure)
      setStatus('error')
    }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    fetchRankings('Đà Nẵng', '100000', DEFAULT_WEIGHTS, controller.signal)
    return () => controller.abort()
  }, [fetchRankings])

  function handleToggleInterest(interest) {
    setWeights((current) => {
      if (Object.hasOwn(current, interest)) {
        const next = { ...current }
        delete next[interest]
        return next
      }
      return { ...current, [interest]: 3 }
    })
  }

  function handleWeightChange(interest, weight) {
    setWeights((current) => ({ ...current, [interest]: weight }))
  }

  function handleSubmit(event) {
    event.preventDefault()
    fetchRankings(city, budgetVnd, weights)
  }

  return (
    <section className="catalog rec-section" aria-labelledby="recommendations-title">
      <div className="section-header">
        <div>
          <span className="badge">Gợi ý thông minh · US-05</span>
          <h1 id="recommendations-title">Điểm tham quan xếp hạng</h1>
          <p className="rec-subtitle">
            Ưu tiên theo tổng trọng số sở thích, sau đó đến chi phí thấp hơn và mã điểm tăng dần.
          </p>
        </div>
        {status === 'ready' && (
          <span className="badge badge-neutral tabular-nums">{items.length} điểm phù hợp</span>
        )}
      </div>

      <PreferenceControls
        city={city}
        budgetVnd={budgetVnd}
        weights={weights}
        pending={status === 'loading'}
        error={error}
        onCityChange={setCity}
        onBudgetChange={setBudgetVnd}
        onToggleInterest={handleToggleInterest}
        onWeightChange={handleWeightChange}
        onSubmit={handleSubmit}
      />

      {status === 'loading' && (
        <div className="loading-state rec-state" role="status">
          <span className="loading-dot" aria-hidden="true" />
          <span>Đang xếp hạng điểm tham quan…</span>
        </div>
      )}

      {status === 'error' && (
        <div className="message rec-state">
          <p className="alert alert-danger" role="alert">
            {error?.message || 'Không tải được gợi ý điểm tham quan. Vui lòng thử lại.'}
          </p>
          <button
            type="button"
            className="btn-primary"
            onClick={() => fetchRankings(city, budgetVnd, weights)}
          >
            Thử lại
          </button>
        </div>
      )}

      {status === 'ready' && items.length === 0 && (
        <div className="glass-panel rec-empty" role="status">
          <h2>Không có điểm tham quan phù hợp</h2>
          <p>{emptyReason || 'Hãy điều chỉnh thành phố, ngân sách hoặc nhóm sở thích để xem gợi ý.'}</p>
        </div>
      )}

      {status === 'ready' && items.length > 0 && (
        <ul className="cards rec-cards">
          {items.map((attraction, index) => (
            <li className="card card-interactive rec-card" key={attraction.id}>
              <div className="card-header">
                <span className="badge tabular-nums">Hạng #{index + 1}</span>
                <span className="badge badge-neutral tabular-nums">Điểm {attraction.score}</span>
              </div>
              <h3>{attraction.name}</h3>
              <div className="rec-chip-row" aria-label="Sở thích khớp">
                {attraction.matchedInterests.length > 0 ? (
                  attraction.matchedInterests.map((interest) => (
                    <span key={interest} className="badge badge-success">{interest}</span>
                  ))
                ) : (
                  <span className="badge badge-neutral">Không khớp sở thích ưu tiên</span>
                )}
              </div>
              <dl>
                <div>
                  <dt>Tham quan</dt>
                  <dd className="tabular-nums">{attraction.visitMinutes} phút</dd>
                </div>
                <div>
                  <dt>Chi phí</dt>
                  <dd className="tabular-nums">{currency.format(attraction.estimatedCostVnd)}</dd>
                </div>
              </dl>
              <button
                type="button"
                className="btn-ghost rec-detail-btn"
                onClick={() => setSelectedAttraction(attraction)}
              >
                Xem chi tiết
              </button>
            </li>
          ))}
        </ul>
      )}

      <AttractionDetailPanel
        attraction={selectedAttraction}
        onClose={() => setSelectedAttraction(null)}
      />
    </section>
  )
}
