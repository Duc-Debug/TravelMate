import { useState } from 'react'
import { ArrowRight, Eye, EyeOff, LayoutGrid, LockKeyhole, LogOut, MapPin, Plus } from 'lucide-react'
import { formatCost, PageBanner, PlacePhoto } from './TripUi.jsx'

const catalogUrl = '/api/admin/catalog'
const sections = [
  { key: 'destinations', label: 'Điểm đến', icon: MapPin },
  { key: 'attractions', label: 'Điểm tham quan', icon: LayoutGrid },
]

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
  const [section, setSection] = useState('attractions')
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
    setSection('attractions')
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

  function deactivate(entry, entrySection = section) {
    const question = entrySection === 'destinations'
      ? `Ngừng sử dụng “${entry.name}” và ẩn các điểm tham quan thuộc điểm đến này khỏi gợi ý mới?`
      : `Ngừng sử dụng “${entry.name}”?`
    if (window.confirm(question)) {
      changeCatalog(`/${entrySection}/${entry.id}/deactivate`, 'POST', undefined, 'Đã ngừng sử dụng.')
    }
  }

  function openEditor(entry, entrySection = section) {
    setNotice('')
    setError('')
    setSection(entrySection)
    setEditor(entry)
  }

  if (!catalog) {
    return <AdminAccess onSubmit={signIn} busy={busy} error={error} />
  }

  const isAttractions = section === 'attractions'
  const entity = isAttractions ? 'điểm tham quan' : 'điểm đến'
  const destinations = new Map(catalog.destinations.map((destination) => [destination.id, destination]))
  const onlyDestination = catalog.destinations.length === 1 ? catalog.destinations[0] : null
  const blocked = busy || stale

  return (
    <section className="admin-catalog" aria-labelledby="admin-title">
      <PageBanner id="admin-title" title="Quản trị danh mục" icon={LayoutGrid}
        description="Thêm, chỉnh sửa và theo dõi trạng thái của các địa điểm.">
        <button className="sign-out" type="button" disabled={busy} onClick={signOut}>
          <LogOut aria-hidden="true" /> Thoát quản trị
        </button>
      </PageBanner>
      <div className="workbench admin-layout">
        <aside className="panel work-panel" aria-labelledby="admin-sidebar-title">
          <h2 id="admin-sidebar-title">Danh mục</h2>
          <div className="admin-switch" aria-label="Loại danh mục" role="group">
            {sections.map(({ key, label, icon: Icon }) => (
              <button key={key} type="button" aria-pressed={section === key} disabled={busy}
                onClick={() => { if (section !== key) openEditor(null, key) }}>
                <Icon aria-hidden="true" /><span>{label}</span>
                <span className="status-pill" aria-hidden="true">{catalog[key].length}</span>
              </button>
            ))}
          </div>
          {isAttractions && onlyDestination && (
            <div className="destination-summary">
              <p className="muted">Điểm đến trong danh mục</p>
              <strong>{onlyDestination.name}</strong>
              <EntryStatus entry={onlyDestination} />
              <EntryActions entry={onlyDestination} blocked={blocked}
                onEdit={() => openEditor(onlyDestination, 'destinations')}
                onDeactivate={() => deactivate(onlyDestination, 'destinations')} />
            </div>
          )}
          {isAttractions && (
            <button className="add-destination" type="button" disabled={blocked}
              onClick={() => openEditor({}, 'destinations')}><Plus aria-hidden="true" /> Thêm điểm đến</button>
          )}
        </aside>
        <section className="panel work-panel" aria-labelledby="catalog-table-title">
          <header className="panel-heading">
            <div>
              <h2 id="catalog-table-title">{isAttractions ? 'Điểm tham quan' : 'Điểm đến'}</h2>
              <p className="muted panel-description">{catalog[section].length} mục trong danh mục</p>
            </div>
            <button type="button" className="admin-primary" disabled={blocked} onClick={() => openEditor({})}>
              <Plus aria-hidden="true" /> Thêm {entity}
            </button>
          </header>
          {notice && <p className="admin-notice" role="status">{notice}</p>}
          {error && <p className="admin-error" role="alert">{error}</p>}
          {stale && <button type="button" disabled={busy} onClick={refresh}>Tải lại danh mục</button>}
          {editor && (
            <CatalogEditor key={editor.id ?? section} entry={editor} isAttractions={isAttractions}
              entity={entity} destinations={catalog.destinations} busy={busy} onSave={save}
              onCancel={() => openEditor(null)} />
          )}
          {catalog[section].length > 0 ? (
            <div className="admin-table-wrap">
              <table className="admin-table" aria-labelledby="catalog-table-title">
                <thead>
                  <tr><th scope="col">Địa điểm</th>{isAttractions && <th scope="col">Sở thích</th>}
                    <th scope="col">Trạng thái</th><th scope="col">Thao tác</th></tr>
                </thead>
                <tbody>
                  {catalog[section].map((entry) => {
                    const destination = destinations.get(entry.destinationId)
                    return (
                      <tr key={entry.id}>
                        <th scope="row">
                          <div className="admin-place">
                            <PlacePhoto id={entry.id} className="admin-thumbnail" />
                            <span className="place-copy">
                              <strong>{entry.name}</strong>
                              {isAttractions && <small>{destination?.name} · {entry.visitMinutes} phút · {formatCost(entry.estimatedCostVnd)}</small>}
                            </span>
                          </div>
                        </th>
                        {isAttractions && <td className="admin-interest">{entry.interest}</td>}
                        <td><EntryStatus entry={entry} destination={destination} /></td>
                        <td>
                          <EntryActions entry={entry} blocked={blocked} onEdit={() => openEditor(entry)}
                            onDeactivate={() => deactivate(entry)} />
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          ) : <p className="muted">Chưa có {entity}.</p>}
        </section>
      </div>
    </section>
  )
}

function AdminAccess({ onSubmit, busy, error }) {
  const [showToken, setShowToken] = useState(false)
  const VisibilityIcon = showToken ? EyeOff : Eye

  return (
    <section className="access-page" aria-labelledby="admin-title">
      <div className="access-image">
        <h2>Quản lý danh mục TravelMate</h2>
        <p>Cập nhật điểm đến và điểm tham quan trong danh mục.</p>
      </div>
      <div className="access-content">
        <span className="access-lock"><LockKeyhole aria-hidden="true" /></span>
        <h1 id="admin-title">Nhập mã truy cập</h1>
        <p className="muted">Dùng mã quản trị để mở danh mục.</p>
        <form className="admin-access" onSubmit={onSubmit}>
          <label className="filter" htmlFor="catalog-token">Mã truy cập quản trị</label>
          <div className="token-field">
            <input id="catalog-token" name="token" type={showToken ? 'text' : 'password'}
              placeholder="Nhập mã quản trị" autoComplete="off" required disabled={busy} />
            <button type="button" className="token-toggle" onClick={() => setShowToken((visible) => !visible)}
              aria-label={showToken ? 'Ẩn mã truy cập' : 'Hiện mã truy cập'}>
              <VisibilityIcon aria-hidden="true" />
            </button>
          </div>
          {error && <p className="admin-error" role="alert">{error}</p>}
          <button className="admin-primary" disabled={busy}>
            <ArrowRight aria-hidden="true" /> {busy ? 'Đang kiểm tra…' : 'Truy cập danh mục'}
          </button>
        </form>
      </div>
    </section>
  )
}

function EntryStatus({ entry, destination }) {
  const status = !entry.active ? 'Đã ngừng sử dụng'
    : destination?.active === false ? 'Ẩn do điểm đến đã ngừng sử dụng' : 'Đang sử dụng'
  return <span className="status-pill" data-inactive={!entry.active || destination?.active === false}>{status}</span>
}

function EntryActions({ entry, blocked, onEdit, onDeactivate }) {
  return (
    <div className="admin-actions">
      <button type="button" disabled={blocked} onClick={onEdit}>Sửa</button>
      {entry.active && <button className="button-danger" type="button" disabled={blocked}
        onClick={onDeactivate}>Ngừng sử dụng</button>}
    </div>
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
