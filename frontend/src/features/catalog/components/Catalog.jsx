import { useCallback, useState } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { getCatalog, writeCatalog } from '../api/catalogApi.js'
import CatalogForm from './CatalogForm.jsx'
import ConfirmDeactivateModal from './ConfirmDeactivateModal.jsx'
import ScheduleDataPanel from './ScheduleDataPanel.jsx'
import styles from './Catalog.module.css'

const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const emptyCatalog = { cities: [], attractions: [], interests: [] }

export default function Catalog({ onSessionEnded }) {
  const { status, data, retry } = useAsyncResource(getCatalog, { initialData: emptyCatalog })
  const [selectedCityId, setSelectedCityId] = useState('')
  const [interest, setInterest] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [editor, setEditor] = useState(null)
  const [confirmTarget, setConfirmTarget] = useState(null)
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState('')
  const [pending, setPending] = useState(false)

  const city = data.cities.find((item) => item.id === selectedCityId) ?? data.cities[0]
  const attractions = data.attractions.filter((item) => item.cityId === city?.id)
  const availableIds = new Set(attractions.map((item) => item.interestId))
  const interests = data.interests.filter((item) => availableIds.has(item.id))
  const normalizedQuery = searchQuery.trim().toLowerCase()

  const visibleAttractions = attractions.filter((attraction) => {
    const matchesInterest = !interest || attraction.interestId === interest
    const matchesQuery =
      !normalizedQuery ||
      attraction.name.toLowerCase().includes(normalizedQuery) ||
      attraction.interest.toLowerCase().includes(normalizedQuery)
    return matchesInterest && matchesQuery
  })

  const hasFilters = Boolean(interest || searchQuery.trim())

  const handleRetry = useCallback(() => {
    setInterest('')
    setSearchQuery('')
    retry()
  }, [retry])

  function openEditor(resource, item = {}) {
    setNotice('')
    setError(null)
    setEditor(resource ? { resource, item } : null)
  }

  function openConfirm(resource, item) {
    setNotice('')
    setError(null)
    setConfirmTarget({ resource, item })
  }

  async function save(resource, id, values) {
    if (pending) return
    setPending(true)
    setError(null)
    setNotice('')
    try {
      const result = await writeCatalog(resource, id, values)
      if (values.active === false) {
        if (resource === 'cities' && selectedCityId === id) {
          setSelectedCityId('')
        }
        setNotice('Đã ngừng sử dụng mục đã chọn.')
      } else {
        setSelectedCityId(resource === 'cities' ? (result?.id ?? '') : (result?.cityId ?? city?.id ?? ''))
        setNotice(id ? 'Đã cập nhật thay đổi.' : 'Đã thêm mới vào danh mục.')
      }
      setEditor(null)
      setConfirmTarget(null)
      handleRetry()
    } catch (failure) {
      if (failure.status === 401) {
        onSessionEnded()
      } else {
        setError(failure)
      }
    } finally {
      setPending(false)
    }
  }

  return (
    <>
      <section className="intro" aria-labelledby="destination-title">
        <span className="badge intro-eyebrow">Quản trị viên · Danh mục điểm đến</span>
        <h1 id="destination-title">Quản lý danh mục</h1>
        <p>
          Cập nhật thành phố và các điểm tham quan theo sở thích, thời lượng và chi phí. Thay đổi
          không ảnh hưởng đến các chuyến đi đã lưu.
        </p>
      </section>

      {(notice || (error && !editor && !confirmTarget)) && (
        <div className={`stack-sm ${styles.feedbackStack}`}>
          {notice && (
            <div className={`alert alert-success ${styles.noticeBanner}`} role="status">
              <span>{notice}</span>
              <button
                type="button"
                className="btn-ghost btn-sm"
                onClick={() => setNotice('')}
              >
                Ẩn
              </button>
            </div>
          )}
          {error && !editor && !confirmTarget && (
            <p className="alert alert-danger" role="alert">
              {error.message}
            </p>
          )}
        </div>
      )}

      {status === 'ready' && (
        <section aria-label="Quản lý thành phố">
          <div className={`toolbar-glass ${styles.cityBar}`}>
            <div className="toolbar-filter">
              {city ? (
                <>
                  <label htmlFor="city-selector">Thành phố</label>
                  <select
                    id="city-selector"
                    value={city.id}
                    disabled={pending}
                    onChange={(event) => {
                      setSelectedCityId(event.target.value)
                      setInterest('')
                      setSearchQuery('')
                    }}
                  >
                    {data.cities.map((item) => (
                      <option key={item.id} value={item.id}>
                        {item.name}
                      </option>
                    ))}
                  </select>
                  <span className="badge badge-neutral">{data.cities.length} thành phố</span>
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    disabled={pending}
                    onClick={() => openEditor('cities', city)}
                  >
                    Sửa thành phố
                  </button>
                  <button
                    type="button"
                    className={`btn-ghost btn-sm ${styles.cardActionDanger}`}
                    disabled={pending}
                    onClick={() => openConfirm('cities', city)}
                  >
                    Ngừng sử dụng
                  </button>
                </>
              ) : (
                <span className="badge badge-warning">Chưa có thành phố nào</span>
              )}
            </div>

            <div className="cluster">
              <button
                type="button"
                className="btn-secondary"
                disabled={pending}
                onClick={() => openEditor('cities')}
              >
                Thêm thành phố
              </button>
              {city && (
                <button
                  type="button"
                  className="btn-primary"
                  disabled={pending}
                  onClick={() => openEditor('attractions', { cityId: city.id })}
                >
                  Thêm điểm tham quan
                </button>
              )}
            </div>
          </div>
        </section>
      )}

      <section className="catalog" aria-labelledby="catalog-title">
        <div className="catalog-header">
          <div>
            <h2 id="catalog-title">Điểm tham quan</h2>
            <p>
              {city
                ? `Đang hiển thị danh mục tại ${city.name}.`
                : 'Thêm thành phố để bắt đầu quản lý điểm tham quan.'}
            </p>
          </div>
          {status === 'ready' && city && (
            <span className="badge badge-neutral">
              {visibleAttractions.length} / {attractions.length} điểm
            </span>
          )}
        </div>

        {status === 'ready' && attractions.length > 0 && (
          <div className="toolbar-glass">
            <div className="toolbar-filter">
              <label htmlFor="attraction-search">Tìm kiếm</label>
              <input
                id="attraction-search"
                type="search"
                className={styles.searchInput}
                value={searchQuery}
                placeholder="Tên điểm hoặc sở thích…"
                onChange={(event) => setSearchQuery(event.target.value)}
              />

              {interests.length > 0 && (
                <>
                  <label htmlFor="interest-filter">Sở thích</label>
                  <select
                    id="interest-filter"
                    value={interest}
                    onChange={(event) => setInterest(event.target.value)}
                  >
                    <option value="">Tất cả</option>
                    {interests.map((item) => (
                      <option key={item.id} value={item.id}>
                        {item.name}
                      </option>
                    ))}
                  </select>
                </>
              )}
            </div>

            {hasFilters && (
              <button
                type="button"
                className="btn-ghost btn-sm"
                onClick={() => {
                  setInterest('')
                  setSearchQuery('')
                }}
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
          emptyMessage={
            hasFilters
              ? 'Không tìm thấy điểm tham quan phù hợp với bộ lọc.'
              : 'Chưa có điểm tham quan nào trong thành phố này.'
          }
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
                  <div>
                    <dt>Thời lượng</dt>
                    <dd>{attraction.visitMinutes} phút</dd>
                  </div>
                  <div>
                    <dt>Chi phí dự kiến</dt>
                    <dd>{currency.format(attraction.estimatedCostVnd)}</dd>
                  </div>
                </dl>
                <div className={styles.cardFooter}>
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    disabled={pending}
                    onClick={() => openEditor('attractions', attraction)}
                  >
                    Chỉnh sửa
                  </button>
                  <button
                    type="button"
                    className={`btn-ghost btn-sm ${styles.cardActionDanger}`}
                    disabled={pending}
                    onClick={() => openConfirm('attractions', attraction)}
                  >
                    Ngừng sử dụng
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </AsyncState>
      </section>

      {status === 'ready' && city && (
        <ScheduleDataPanel city={city} attractions={attractions} onSessionEnded={onSessionEnded} />
      )}

      {editor && (
        <CatalogForm
          editor={editor}
          cities={data.cities}
          interests={data.interests}
          error={error}
          pending={pending}
          onSave={save}
          onCancel={() => openEditor(null)}
        />
      )}

      {confirmTarget && (
        <ConfirmDeactivateModal
          target={confirmTarget}
          pending={pending}
          error={error}
          onConfirm={() => save(confirmTarget.resource, confirmTarget.item.id, { active: false })}
          onCancel={() => setConfirmTarget(null)}
        />
      )}
    </>
  )
}
