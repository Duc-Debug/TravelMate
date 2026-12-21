import { useState } from 'react'
import AttractionCards from './AttractionCards.jsx'

export default function Suggestions() {
  const [result, setResult] = useState({ status: 'idle', attractions: [] })

  async function suggest(event) {
    event.preventDefault()
    const interest = new FormData(event.currentTarget).get('interest').trim()
    const query = new URLSearchParams({ interest })
    setResult({ status: 'loading', attractions: [] })
    try {
      const response = await fetch(`/api/suggestions?${query}`, { cache: 'no-store' })
      if (!response.ok) throw new Error()
      setResult({ status: 'ready', attractions: await response.json() })
    } catch {
      setResult({ status: 'error', attractions: [] })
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
        <button className="admin-primary" disabled={result.status === 'loading'}>Tạo gợi ý mới</button>
      </form>
      {result.status === 'loading' && <p role="status">Đang tìm điểm tham quan…</p>}
      {result.status === 'error' && <p role="alert">Không tải được gợi ý. Hãy thử lại.</p>}
      {result.status === 'ready' && (
        result.attractions.length > 0
          ? <AttractionCards attractions={result.attractions} />
          : <p role="status">Chưa có điểm tham quan phù hợp.</p>
      )}
    </section>
  )
}
