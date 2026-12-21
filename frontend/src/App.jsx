import { useEffect, useState } from 'react'
import { ArrowRight, LockKeyhole, MapPin, Send } from 'lucide-react'
import AttractionCards from './AttractionCards.jsx'
import CatalogAdmin from './CatalogAdmin.jsx'
import { SavedItineraryPage, SavedItineraries } from './SavedItineraries.jsx'
import Suggestions from './Suggestions.jsx'

export default function App() {
  const path = window.location.pathname.replace(/\/$/, '')
  const itinerary = path.match(/^\/lich-trinh\/([^/]+)$/)
  let page = <PublicCatalog />
  if (path === '/quan-tri') page = <CatalogAdmin />
  if (path === '/goi-y') page = <Suggestions />
  if (path === '/lich-trinh') page = <SavedItineraries />
  if (itinerary) page = <SavedItineraryPage id={itinerary[1]} />

  return (
    <>
      <header className="site-header">
        <div className="container site-header-inner">
          <a className="brand" href="/"><span className="brand-mark"><Send aria-hidden="true" /></span>TravelMate</a>
          <nav className="site-nav" aria-label="Điều hướng chính">
            <a href="/" aria-current={path === '' ? 'page' : undefined}>Khám phá</a>
            <a href="/goi-y" aria-current={path === '/goi-y' ? 'page' : undefined}>Gợi ý</a>
            <a href="/lich-trinh" aria-current={path === '/lich-trinh' || itinerary ? 'page' : undefined}>Lịch đã lưu</a>
          </nav>
          <a className="admin-nav" href="/quan-tri" aria-current={path === '/quan-tri' ? 'page' : undefined}>
            <LockKeyhole aria-hidden="true" /> Quản trị danh mục
          </a>
        </div>
      </header>
      <main className="container">{page}</main>
    </>
  )
}

function PublicCatalog() {
  const [request, setRequest] = useState({ status: 'loading', attractions: [] })
  const [attempt, setAttempt] = useState(0)
  const [interest, setInterest] = useState('')

  useEffect(() => {
    const controller = new AbortController()

    async function loadCatalog() {
      try {
        const response = await fetch('/api/attractions', { signal: controller.signal })
        if (!response.ok) throw new Error('Catalog request failed')
        const attractions = await response.json()
        if (!controller.signal.aborted) setRequest({ status: 'ready', attractions })
      } catch {
        if (!controller.signal.aborted) setRequest({ status: 'error', attractions: [] })
      }
    }

    loadCatalog()
    return () => controller.abort()
  }, [attempt])

  const interests = [...new Set(request.attractions.map((attraction) => attraction.interest))]
  const visibleAttractions = interest
    ? request.attractions.filter((attraction) => attraction.interest === interest)
    : request.attractions

  function retry() {
    setRequest({ status: 'loading', attractions: [] })
    setInterest('')
    setAttempt((previous) => previous + 1)
  }

  return (
    <>
      <section className="intro" aria-labelledby="destination-title">
        <div className="intro-content">
          <span className="hero-location"><MapPin aria-hidden="true" /> Đà Nẵng, Việt Nam</span>
          <h1 id="destination-title">Khám phá cùng<br />TravelMate</h1>
          <p>Tìm điểm tham quan theo sở thích, thời lượng và chi phí dự kiến.</p>
          <a className="button button-lime" href="/goi-y"><ArrowRight aria-hidden="true" /> Tạo lịch của bạn</a>
        </div>
      </section>
      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
            {request.status === 'ready' && <p>{visibleAttractions.length} điểm trong danh mục</p>}
          </div>
          {request.status === 'ready' && interests.length > 0 && (
            <div className="interest-filters" role="group" aria-label="Sở thích">
              <span aria-hidden="true">Sở thích</span>
              {['', ...interests].map((item) => (
                <button type="button" key={item} aria-pressed={interest === item} onClick={() => setInterest(item)}>
                  {item || 'Tất cả'}
                </button>
              ))}
            </div>
          )}
        </div>
        {request.status === 'loading' && <p role="status">Đang tải danh mục…</p>}
        {request.status === 'error' && (
          <div className="message">
            <p role="alert">Không tải được danh mục. Hãy kiểm tra backend rồi thử lại.</p>
            <button type="button" onClick={retry}>Thử lại</button>
          </div>
        )}
        {request.status === 'ready' && (
          visibleAttractions.length > 0 ? (
            <AttractionCards attractions={visibleAttractions} />
          ) : <p role="status">Chưa có điểm tham quan phù hợp.</p>
        )}
      </section>
    </>
  )
}
