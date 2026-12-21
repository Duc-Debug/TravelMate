import { useState } from 'react'
import { Bookmark, Sparkles } from 'lucide-react'
import { formatCost, PageBanner, PlacePhoto, TripTotals } from './TripUi.jsx'
import { rememberItinerary } from './itineraryLinks.js'

export default function Suggestions() {
  const [result, setResult] = useState({ status: 'idle', attractions: [] })
  const [selectedIds, setSelectedIds] = useState([])
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState('')

  async function suggest(event) {
    event.preventDefault()
    const interest = new FormData(event.currentTarget).get('interest').trim()
    const query = new URLSearchParams({ interest })
    setSelectedIds([])
    setSaveError('')
    setResult({ status: 'loading', attractions: [] })
    try {
      const response = await fetch(`/api/suggestions?${query}`, { cache: 'no-store' })
      if (!response.ok) throw new Error()
      setResult({ status: 'ready', attractions: await response.json() })
    } catch {
      setResult({ status: 'error', attractions: [] })
    }
  }

  function selectAttraction(id, selected) {
    setSelectedIds((ids) => selected ? [...ids, id] : ids.filter((item) => item !== id))
  }

  async function saveItinerary(event) {
    event.preventDefault()
    const title = new FormData(event.currentTarget).get('title').trim()
    if (!title) {
      setSaveError('Nhập tên lịch trình.')
      return
    }

    setSaveError('')
    setSaving(true)
    try {
      const response = await fetch('/api/itineraries', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, attractionIds: selectedIds }),
      })
      if (response.status === 409) {
        setSaveError('Một điểm đã chọn vừa ngừng sử dụng. Hãy tạo gợi ý mới rồi chọn lại.')
        return
      }
      if (!response.ok) throw new Error()
      const itinerary = await response.json()
      rememberItinerary(itinerary)
      window.location.assign(`/lich-trinh/${encodeURIComponent(itinerary.id)}`)
    } catch {
      setSaveError('Không lưu được lịch. Hãy thử lại.')
    } finally {
      setSaving(false)
    }
  }

  const attractionsById = new Map(result.attractions.map((attraction) => [attraction.id, attraction]))
  const selected = selectedIds.map((id) => attractionsById.get(id))

  return (
    <section className="trip-page" aria-labelledby="suggestions-title">
      <PageBanner id="suggestions-title" title="Gợi ý cho chuyến đi" icon={Sparkles}
        description="Tìm điểm tham quan theo sở thích và lưu các điểm đã chọn vào lịch của bạn." />
      <div className="workbench suggestion-layout">
        <section className="panel work-panel" aria-labelledby="suggestion-filter-title">
          <h2 id="suggestion-filter-title">Chọn sở thích</h2>
          <form className="suggestion-form" onSubmit={suggest}>
            <label className="filter">
              Nhóm sở thích (tùy chọn)
              <input name="interest" placeholder="Ví dụ: Văn hóa" maxLength={200} disabled={saving} />
            </label>
            <button className="admin-primary" disabled={result.status === 'loading' || saving}>
              <Sparkles aria-hidden="true" /> Tạo gợi ý mới
            </button>
          </form>
          <div className="suggestion-results">
            <div className="panel-heading">
              <h3>Điểm tham quan gợi ý</h3>
              {result.attractions.length > 0 && (
                <span className="status-pill" role="status">{selected.length} / {result.attractions.length} đã chọn</span>
              )}
            </div>
            {result.status === 'idle' && <p className="muted">Tạo gợi ý để xem các điểm bạn có thể thêm vào lịch.</p>}
            {result.status === 'loading' && <p role="status">Đang tìm điểm tham quan…</p>}
            {result.status === 'error' && <p className="admin-error" role="alert">Không tải được gợi ý. Hãy thử lại.</p>}
            {result.status === 'ready' && result.attractions.length === 0 && (
              <p role="status">Chưa có điểm tham quan phù hợp.</p>
            )}
            {result.attractions.length > 0 && (
              <ul className="choice-list">
                {result.attractions.map((attraction) => (
                  <li key={attraction.id}>
                    <label className="visit-choice">
                      <input type="checkbox" checked={selectedIds.includes(attraction.id)} disabled={saving}
                        aria-label={`Chọn ${attraction.name}`}
                        onChange={(event) => selectAttraction(attraction.id, event.target.checked)} />
                      <PlacePhoto id={attraction.id} className="thumbnail" />
                      <span className="place-copy">
                        <strong>{attraction.name}</strong>
                        <small>{attraction.interest} · {attraction.visitMinutes} phút · {formatCost(attraction.estimatedCostVnd)}</small>
                      </span>
                    </label>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </section>
        <section className="panel work-panel" aria-labelledby="save-itinerary-title">
          <div>
            <h2 id="save-itinerary-title">Đặt tên và lưu lịch</h2>
            <p className="muted panel-description">Các điểm được lưu theo thứ tự bạn chọn.</p>
          </div>
          <form className="itinerary-form" onSubmit={saveItinerary}>
            <label className="filter">
              Tên lịch trình
              <input name="title" placeholder="Một ngày ở Đà Nẵng" required maxLength={200} disabled={saving} />
            </label>
            {selected.length > 0 && (
              <ol className="selection-order">
                {selected.map((visit, index) => (
                  <li key={visit.id}><span className="stop-order" aria-hidden="true">{index + 1}</span>{visit.name}</li>
                ))}
              </ol>
            )}
            <TripTotals visits={selected} />
            {saveError && <p className="admin-error" role="alert">{saveError}</p>}
            <button className="admin-primary" disabled={selected.length === 0 || saving}>
              <Bookmark aria-hidden="true" /> {saving ? 'Đang lưu…' : 'Lưu lịch'}
            </button>
          </form>
        </section>
      </div>
    </section>
  )
}
