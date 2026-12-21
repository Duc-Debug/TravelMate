import { useCallback, useState } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import CatalogForm from './CatalogForm.jsx'
import { getCatalog, writeCatalog } from '../api/catalogApi.js'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const emptyCatalog = { cities: [], attractions: [], interests: [] }

export default function Catalog({ onSessionEnded }) {
  const { status, data, retry } = useAsyncResource(getCatalog, { initialData: emptyCatalog })
  const [selected, setSelected] = useState('')
  const [editor, setEditor] = useState(null)
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState('')
  const [pending, setPending] = useState(false)
  const city = data.cities.find(item => item.id === selected) ?? data.cities[0]
  const attractions = data.attractions.filter(item => item.cityId === city?.id)
  const [interest, setInterest] = useState('')

  const availableIds = new Set(attractions.map((item) => item.interestId))
  const interests = data.interests.filter((item) => availableIds.has(item.id))
  const visibleAttractions = interest
    ? attractions.filter((attraction) => attraction.interestId === interest)
    : attractions

  const handleRetry = useCallback(() => {
    setInterest('')
    retry()
  }, [retry])

  function edit(resource, item = {}) {
    setNotice('')
    setError(null)
    setEditor(resource ? { resource, item } : null)
  }

  async function save(resource, id, values) {
    if (pending) return
    setPending(true)
    setError(null)
    setNotice('')
    try {
      const result = await writeCatalog(resource, id, values)
      setSelected(resource === 'cities' ? result?.id ?? '' : result?.cityId ?? city.id)
      setEditor(null)
      setNotice(values.active === false ? 'Đã ngừng sử dụng.' : 'Đã lưu thay đổi.')
      handleRetry()
    } catch (failure) {
      if (failure.status === 401) onSessionEnded()
      else setError(failure)
    } finally {
      setPending(false)
    }
  }

  function actions(resource, item) {
    return (
      <div className="catalog-actions">
        <button className="btn-ghost btn-sm" disabled={pending || !!editor}
          onClick={() => edit(resource, item)}>Sửa</button>
        <button className="btn-ghost btn-sm" disabled={pending || !!editor}
          onClick={() => {
            if (window.confirm('Ngừng sử dụng ' + item.name + '? Lịch đã lưu vẫn được giữ.')) {
              save(resource, item.id, { active: false })
            }
          }}>Ngừng sử dụng</button>
      </div>
    )
  }

  return (
    <>
      <section className="intro" aria-labelledby="destination-title">
        <span className="badge intro-eyebrow">Quản trị viên</span>
        <h1 id="destination-title">Quản lý danh mục</h1>
        <p>Chọn thành phố để cập nhật các điểm tham quan. Thay đổi không ảnh hưởng lịch đã lưu.</p>
      </section>
      {notice && <p role="status">{notice}</p>}
      {error && <p className="alert alert-danger" role="alert">{error.message}</p>}
      {status === 'ready' && (
        <section className="catalog" aria-label="Thành phố">
          <div className="catalog-actions">
            {city && <>
              <label>Thành phố
                <select value={city.id} disabled={pending || !!editor}
                  onChange={event => { setSelected(event.target.value); setInterest('') }}>
                  {data.cities.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              </label>
              {actions('cities', city)}
            </>}
            <button className="btn-primary" disabled={pending || !!editor}
              onClick={() => edit('cities')}>Thêm thành phố</button>
            {city && <button className="btn-primary" disabled={pending || !!editor}
              onClick={() => edit('attractions', { cityId: city.id })}>Thêm điểm</button>}
          </div>
          {editor && <CatalogForm editor={editor} cities={data.cities} interests={data.interests} error={error}
            pending={pending} onSave={save} onCancel={() => edit(null)} />}
        </section>
      )}
      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
            <p>{city?.name ?? 'Thêm thành phố để bắt đầu.'}</p>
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
                {interests.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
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
                {actions('attractions', attraction)}
              </li>
            ))}
          </ul>
        </AsyncState>
      </section>
    </>
  )
}
