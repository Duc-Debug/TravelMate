import { useState } from 'react'

const catalogUrl = '/api/admin/catalog'
const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

async function catalogRequest(token, path = '', method = 'GET', data) {
  const headers = { 'X-Catalog-Admin-Token': token }
  if (data) headers['Content-Type'] = 'application/json'
  const response = await fetch(catalogUrl + path, {
    method,
    headers,
    body: data ? JSON.stringify(data) : undefined,
  })
  if (response.status === 403) throw new Error('Mã truy cập quản trị không hợp lệ.')
  if (response.status === 503) throw new Error('Máy chủ chưa bật quản trị danh mục.')
  if (response.status === 404) throw new Error('Không tìm thấy mục trong danh mục.')
  if (response.status === 400) throw new Error('Dữ liệu không hợp lệ. Hãy kiểm tra các trường và thử lại.')
  if (!response.ok) throw new Error('Không thể cập nhật danh mục. Hãy thử lại.')
  return response.status === 204 ? null : response.json()
}

export default function CatalogAdmin() {
  const [token, setToken] = useState('')
  const [catalog, setCatalog] = useState(null)
  const [section, setSection] = useState('destinations')
  const [editor, setEditor] = useState(null)
  const [busy, setBusy] = useState(false)
  const [stale, setStale] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  async function signIn(event) {
    event.preventDefault()
    const enteredToken = new FormData(event.currentTarget).get('token').trim()
    if (!enteredToken) {
      setError('Nhập mã truy cập quản trị.')
      return
    }
    setBusy(true)
    setError('')
    try {
      setCatalog(await catalogRequest(enteredToken))
      setToken(enteredToken)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  function signOut() {
    setToken('')
    setCatalog(null)
    setEditor(null)
    setSection('destinations')
    setStale(false)
    setNotice('')
    setError('')
  }

  async function refresh() {
    setError('')
    setBusy(true)
    try {
      setCatalog(await catalogRequest(token))
      setStale(false)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  async function changeCatalog(path, method, data, message) {
    setBusy(true)
    setNotice('')
    setError('')
    try {
      await catalogRequest(token, path, method, data)
      setEditor(null)
      setNotice(message)
      setStale(true)
      setCatalog(await catalogRequest(token))
      setStale(false)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  function save(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const data = { name: fields.get('name').trim() }
    if (section === 'attractions') {
      data.destinationId = fields.get('destinationId')
      data.interest = fields.get('interest').trim()
      data.visitMinutes = Number(fields.get('visitMinutes'))
      data.estimatedCostVnd = Number(fields.get('estimatedCostVnd'))
    }
    if (!data.name || data.interest === '') {
      setError('Tên và nhóm sở thích cần có nội dung.')
      return
    }
    const id = editor.id
    changeCatalog(id ? `/${section}/${id}` : `/${section}`,
      id ? 'PUT' : 'POST', data, id ? 'Đã lưu thay đổi.' : 'Đã thêm vào danh mục.')
  }

  function deactivate(entry) {
    const question = section === 'destinations'
      ? `Ngừng sử dụng “${entry.name}” và ẩn các điểm tham quan thuộc điểm đến này khỏi gợi ý mới?`
      : `Ngừng sử dụng “${entry.name}”?`
    if (window.confirm(question)) {
      changeCatalog(`/${section}/${entry.id}/deactivate`, 'POST', undefined, 'Đã ngừng sử dụng.')
    }
  }

  function openEditor(entry) {
    setNotice('')
    setError('')
    setEditor(entry)
  }

  const isAttractions = section === 'attractions'
  const entity = isAttractions ? 'điểm tham quan' : 'điểm đến'
  const destinations = new Map(catalog?.destinations.map((destination) => [destination.id, destination]))

  return (
    <section className="admin-catalog" aria-labelledby="admin-title">
      <div className="admin-heading">
        <h1 id="admin-title">Quản trị danh mục</h1>
        {catalog && <button type="button" disabled={busy} onClick={signOut}>Thoát quản trị</button>}
      </div>

      {!catalog ? (
        <form className="admin-panel admin-access" onSubmit={signIn}>
          <label htmlFor="catalog-token">Mã truy cập quản trị</label>
          <input id="catalog-token" name="token" type="password" autoComplete="off" required disabled={busy} />
          {error && <p className="admin-error" role="alert">{error}</p>}
          <button className="admin-primary" disabled={busy}>{busy ? 'Đang kiểm tra…' : 'Mở danh mục'}</button>
        </form>
      ) : (
        <>
          <div className="admin-toolbar">
            <div className="admin-switch" aria-label="Loại danh mục" role="group">
              {[['destinations', 'Điểm đến'], ['attractions', 'Điểm tham quan']].map(([key, label]) => (
                <button key={key} type="button" aria-pressed={section === key} disabled={busy} onClick={() => {
                  if (section !== key) {
                    setSection(key)
                    openEditor(null)
                  }
                }}>{label}</button>
              ))}
            </div>
            <button type="button" className="admin-primary" disabled={busy || stale} onClick={() => openEditor({})}>
              Thêm {entity}
            </button>
          </div>
          {notice && <p className="admin-notice" role="status">{notice}</p>}
          {error && <p className="admin-error" role="alert">{error}</p>}
          {stale && <button type="button" disabled={busy} onClick={refresh}>Tải lại danh mục</button>}
          {editor && (
            <CatalogEditor key={editor.id ?? section} entry={editor} isAttractions={isAttractions}
              entity={entity} destinations={catalog.destinations} busy={busy} onSave={save}
              onCancel={() => openEditor(null)} />
          )}
          <ul className="admin-entries" aria-label={isAttractions ? 'Điểm tham quan' : 'Điểm đến'}>
            {catalog[section].map((entry) => {
              const destination = destinations.get(entry.destinationId)
              const status = !entry.active ? 'Đã ngừng sử dụng'
                : destination?.active === false ? 'Ẩn do điểm đến đã ngừng sử dụng' : 'Đang sử dụng'
              return (
                <li key={entry.id} className="admin-panel admin-entry">
                  <div>
                    <h2>{entry.name}</h2>
                    {isAttractions && (
                      <p>{destination?.name} · {entry.interest} · {entry.visitMinutes} phút · {currency.format(entry.estimatedCostVnd)}</p>
                    )}
                    <p>{status}</p>
                  </div>
                  <div className="admin-actions">
                    <button type="button" disabled={busy || stale} onClick={() => openEditor(entry)}>Sửa</button>
                    {entry.active && <button type="button" disabled={busy || stale} onClick={() => deactivate(entry)}>
                      Ngừng sử dụng
                    </button>}
                  </div>
                </li>
              )
            })}
          </ul>
          {catalog[section].length === 0 && <p>Chưa có {entity}.</p>}
        </>
      )}
    </section>
  )
}

function CatalogEditor({ entry, isAttractions, entity, destinations, busy, onSave, onCancel }) {
  return (
    <form className="admin-panel admin-editor" onSubmit={onSave}>
      <h2>{entry.id ? 'Sửa' : 'Thêm'} {entity}</h2>
      <fieldset disabled={busy}>
        <label>
          Tên {entity}
          <input autoFocus name="name" defaultValue={entry.name} required maxLength={200} />
        </label>
        {isAttractions && (
          <>
            <label>
              Điểm đến
              <select name="destinationId" defaultValue={entry.destinationId ?? ''} required>
                <option value="" disabled>Chọn điểm đến</option>
                {destinations.map((destination) => (
                  <option key={destination.id} value={destination.id}>
                    {destination.name}{destination.active ? '' : ' (Đã ngừng sử dụng)'}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Nhóm sở thích
              <input name="interest" defaultValue={entry.interest} required maxLength={200} />
            </label>
            <label>
              Thời lượng (phút)
              <input name="visitMinutes" type="number" min="1" max="2147483647" step="1"
                defaultValue={entry.visitMinutes} required />
            </label>
            <label>
              Chi phí dự kiến (VND)
              <input name="estimatedCostVnd" type="number" min="0" max="2147483647" step="1"
                defaultValue={entry.estimatedCostVnd ?? 0} required />
            </label>
          </>
        )}
      </fieldset>
      <div className="admin-actions">
        <button className="admin-primary" disabled={busy}>{busy ? 'Đang lưu…' : 'Lưu'}</button>
        <button type="button" disabled={busy} onClick={onCancel}>Hủy</button>
      </div>
    </form>
  )
}
