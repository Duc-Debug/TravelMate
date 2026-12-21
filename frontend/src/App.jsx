import { useEffect, useState } from 'react'
import CatalogAdmin from './CatalogAdmin.jsx'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

export default function App() {
  const isAdmin = window.location.pathname.replace(/\/$/, '') === '/quan-tri'

  return (
    <>
      <header className="site-header">
        <div className="container site-header-inner">
          <a className="brand" href="/"><span className="brand-mark" aria-hidden="true">T</span>TravelMate</a>
          <a className="site-nav" href={isAdmin ? '/' : '/quan-tri'}>{isAdmin ? 'Khám phá' : 'Quản trị danh mục'}</a>
        </div>
      </header>
      <main className="container">{isAdmin ? <CatalogAdmin /> : <PublicCatalog />}</main>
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
        <h1 id="destination-title">Khám phá cùng TravelMate</h1>
        <p>Xem các điểm tham quan theo sở thích, thời lượng và chi phí dự kiến.</p>
      </section>
      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
          </div>
          {request.status === 'ready' && interests.length > 0 && (
            <label className="filter">
              Sở thích
              <select value={interest} onChange={(event) => setInterest(event.target.value)}>
                <option value="">Tất cả</option>
                {interests.map((item) => <option key={item} value={item}>{item}</option>)}
              </select>
            </label>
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
          ) : <p role="status">Chưa có điểm tham quan phù hợp.</p>
        )}
      </section>
    </>
  )
}
