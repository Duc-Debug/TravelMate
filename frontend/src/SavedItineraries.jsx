import { useEffect, useState } from 'react'
import { Bookmark, ChevronRight, Clock3, Wallet } from 'lucide-react'
import { formatCost, PageBanner, PlacePhoto, TripTotals } from './TripUi.jsx'
import { readItineraryLinks } from './itineraryLinks.js'

export function SavedItineraries() {
  return <SavedWorkspace />
}

export function SavedItineraryPage({ id }) {
  return <SavedWorkspace id={id} />
}

function SavedWorkspace({ id }) {
  const [links] = useState(readItineraryLinks)
  const selectedId = id ?? links[0]?.id

  return (
    <section className="trip-page" aria-labelledby="saved-list-title">
      <PageBanner id="saved-list-title" title="Lịch đã lưu" icon={Bookmark}
        description="Mở lại lịch trong danh sách đã lưu trên trình duyệt này hoặc qua đường dẫn của lịch." />
      <div className="workbench saved-layout">
        <aside className="panel work-panel" aria-labelledby="saved-links-title">
          <h2 id="saved-links-title">Lịch của bạn</h2>
          {links.length > 0 ? (
            <ul className="saved-links">
              {links.map((link) => (
                <li key={link.id}>
                  <a href={`/lich-trinh/${encodeURIComponent(link.id)}`}
                    aria-current={selectedId === link.id ? 'true' : undefined}>
                    <span className="saved-link-icon"><Bookmark aria-hidden="true" /></span>
                    <strong>{link.title}</strong><ChevronRight aria-hidden="true" />
                  </a>
                </li>
              ))}
            </ul>
          ) : <p className="muted">Chưa có lịch nào được lưu từ trình duyệt này.</p>}
          <a className="button" href="/goi-y">Tạo lịch từ gợi ý</a>
        </aside>
        {selectedId && <ItineraryDetails key={selectedId} id={selectedId} />}
      </div>
    </section>
  )
}

function ItineraryDetails({ id }) {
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
    <article className="panel work-panel" aria-labelledby="saved-trip-title">
      <h2 id="saved-trip-title">{result.status === 'ready' ? result.itinerary.title : 'Chi tiết lịch'}</h2>
      {result.status === 'loading' && <p role="status">Đang mở lịch…</p>}
      {result.status === 'missing' && <p role="status">Không tìm thấy lịch này.</p>}
      {result.status === 'error' && (
        <div>
          <p className="admin-error" role="alert">Không mở được lịch. Hãy thử lại.</p>
          <button type="button" onClick={retry}>Thử lại</button>
        </div>
      )}
      {result.status === 'ready' && (
        <>
          <TripTotals visits={result.itinerary.visits} />
          <h3>Điểm dừng theo thứ tự</h3>
          <ol className="saved-visits">
            {result.itinerary.visits.map((visit, index) => (
              <li key={visit.attractionId}>
                <span className="stop-order" aria-hidden="true">{index + 1}</span>
                <PlacePhoto id={visit.attractionId} className="thumbnail" />
                <div className="place-copy"><strong>{visit.name}</strong><small>{visit.interest}</small></div>
                <dl className="visit-metrics">
                  <div><Clock3 aria-hidden="true" /><dt>Thời lượng</dt><dd>{visit.visitMinutes} phút</dd></div>
                  <div><Wallet aria-hidden="true" /><dt>Chi phí</dt><dd>{formatCost(visit.estimatedCostVnd)}</dd></div>
                </dl>
              </li>
            ))}
          </ol>
          <p className="muted">Thời lượng và chi phí được ghi nhận tại thời điểm lưu lịch.</p>
        </>
      )}
    </article>
  )
}
