import { useEffect, useState } from 'react'
import AttractionCards from './AttractionCards.jsx'
import { readItineraryLinks } from './itineraryLinks.js'

export function SavedItineraries() {
  const [links] = useState(readItineraryLinks)

  return (
    <section className="trip-page" aria-labelledby="saved-list-title">
      <h1 id="saved-list-title">Lịch đã lưu</h1>
      {links.length > 0 ? (
        <ul className="saved-links">
          {links.map((link) => (
            <li key={link.id}><a href={`/lich-trinh/${encodeURIComponent(link.id)}`}>{link.title}</a></li>
          ))}
        </ul>
      ) : <p>Chưa có lịch nào được lưu từ trình duyệt này.</p>}
      <p><a href="/goi-y">Tạo lịch từ gợi ý</a></p>
    </section>
  )
}

export function SavedItineraryPage({ id }) {
  const [result, setResult] = useState({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()

    async function load() {
      try {
        const response = await fetch(`/api/itineraries/${encodeURIComponent(id)}`, { signal: controller.signal })
        if (response.status === 404) {
          if (!controller.signal.aborted) setResult({ status: 'missing' })
          return
        }
        if (!response.ok) throw new Error()
        const itinerary = await response.json()
        if (!controller.signal.aborted) setResult({ status: 'ready', itinerary })
      } catch {
        if (!controller.signal.aborted) setResult({ status: 'error' })
      }
    }

    load()
    return () => controller.abort()
  }, [id, attempt])

  function retry() {
    setResult({ status: 'loading' })
    setAttempt((previous) => previous + 1)
  }

  return (
    <section className="trip-page" aria-labelledby="saved-trip-title">
      <h1 id="saved-trip-title">{result.status === 'ready' ? result.itinerary.title : 'Lịch trình đã lưu'}</h1>
      {result.status === 'loading' && <p role="status">Đang mở lịch…</p>}
      {result.status === 'missing' && <p role="status">Không tìm thấy lịch này.</p>}
      {result.status === 'error' && (
        <div className="message">
          <p role="alert">Không mở được lịch. Hãy thử lại.</p>
          <button type="button" onClick={retry}>Thử lại</button>
        </div>
      )}
      {result.status === 'ready' && (
        <section aria-labelledby="saved-visits-title">
          <h2 id="saved-visits-title">Điểm tham quan</h2>
          <AttractionCards ordered attractions={result.itinerary.visits.map((visit) => ({ ...visit, id: visit.attractionId }))} />
        </section>
      )}
      <p><a href="/lich-trinh">Xem danh sách lịch đã lưu</a></p>
    </section>
  )
}
