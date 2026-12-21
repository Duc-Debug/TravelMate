import { useEffect, useState } from 'react'
import { getTrips } from './api.js'

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeZone: 'UTC' })

export default function SavedTrips({ onSessionEnded }) {
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState({ status: 'loading', trips: [] })

  useEffect(() => {
    const controller = new AbortController()
    getTrips(controller.signal).then((trips) => {
      if (!controller.signal.aborted) setResult({ status: 'ready', trips })
    }).catch((error) => {
      if (controller.signal.aborted) return
      if (error.status === 401) onSessionEnded()
      else setResult({ status: 'error', trips: [] })
    })
    return () => controller.abort()
  }, [attempt, onSessionEnded])

  function retry() {
    setResult({ status: 'loading', trips: [] })
    setAttempt((previous) => previous + 1)
  }

  return (
    <section className="catalog" aria-labelledby="trips-title">
      <h1 id="trips-title">Chuyến đi của tôi</h1>
      {result.status === 'loading' && <p className="session-message" role="status">Đang tải chuyến đi…</p>}
      {result.status === 'error' && (
        <div className="message session-message">
          <p role="alert">Không tải được chuyến đi. Vui lòng thử lại.</p>
          <button type="button" onClick={retry}>Thử lại</button>
        </div>
      )}
      {result.status === 'ready' && (result.trips.length ? (
        <ul className="cards trip-cards">
          {result.trips.map((trip) => (
            <li className="card" key={trip.id}>
              <h2>{trip.title}</h2>
              <time dateTime={trip.date}>{dateFormat.format(new Date(trip.date))}</time>
              <p>{trip.itinerary}</p>
            </li>
          ))}
        </ul>
      ) : <p className="session-message" role="status">Chưa có chuyến đi đã lưu.</p>)}
    </section>
  )
}
