import { useState } from 'react'
import AttractionCards from './AttractionCards.jsx'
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

  return (
    <section className="trip-page" aria-labelledby="suggestions-title">
      <h1 id="suggestions-title">Gợi ý điểm tham quan</h1>
      <form className="suggestion-form" onSubmit={suggest}>
        <label className="filter">
          Nhóm sở thích (tùy chọn)
          <input name="interest" placeholder="Ví dụ: Văn hóa" maxLength={200} />
        </label>
        <button className="admin-primary" disabled={result.status === 'loading' || saving}>Tạo gợi ý mới</button>
      </form>
      {result.status === 'loading' && <p role="status">Đang tìm điểm tham quan…</p>}
      {result.status === 'error' && <p role="alert">Không tải được gợi ý. Hãy thử lại.</p>}
      {result.status === 'ready' && (
        result.attractions.length > 0 ? (
          <>
            <AttractionCards attractions={result.attractions} renderAction={(attraction) => (
              <label className="visit-choice">
                <input type="checkbox" checked={selectedIds.includes(attraction.id)} disabled={saving}
                  aria-label={`Chọn ${attraction.name}`}
                  onChange={(event) => selectAttraction(attraction.id, event.target.checked)} />
                Chọn cho lịch
              </label>
            )} />
            <form className="suggestion-form" onSubmit={saveItinerary}>
              <label className="filter">
                Tên lịch trình
                <input name="title" required maxLength={200} disabled={saving} />
              </label>
              <button className="admin-primary" disabled={selectedIds.length === 0 || saving}>
                {saving ? 'Đang lưu…' : 'Lưu lịch'}
              </button>
            </form>
            {saveError && <p className="admin-error" role="alert">{saveError}</p>}
          </>
        ) : <p role="status">Chưa có điểm tham quan phù hợp.</p>
      )}
    </section>
  )
}
