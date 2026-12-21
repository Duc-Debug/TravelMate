export default function CatalogForm({ editor, cities, interests, error, pending, onSave, onCancel }) {
  const { resource, item } = editor
  const isCity = resource === 'cities'
  const fields = error?.fields ?? {}

  function submit(event) {
    event.preventDefault()
    const data = Object.fromEntries(new FormData(event.currentTarget))
    data.name = data.name.trim()
    if (!isCity) {
      data.visitMinutes = Number(data.visitMinutes)
      data.estimatedCostVnd = Number(data.estimatedCostVnd)
    }
    onSave(resource, item.id, data)
  }

  function input(name, label, min) {
    return (
      <label>
        {label}
        <input name={name} defaultValue={item[name] ?? ''} required
          type={min == null ? 'text' : 'number'} min={min}
          max={min == null ? undefined : 2147483647}
          aria-invalid={!!fields[name]} />
        {fields[name] && <span role="alert">{fields[name]}</span>}
      </label>
    )
  }

  return (
    <form className="card catalog-form" onSubmit={submit}>
      <h3>{item.id ? 'Sửa' : 'Thêm'} {isCity ? 'thành phố' : 'điểm tham quan'}</h3>
      {input('name', isCity ? 'Tên thành phố' : 'Tên điểm')}
      {!isCity && <>
        <label>Thành phố
          <select name="cityId" required defaultValue={item.cityId}>
            {cities.map(city => <option key={city.id} value={city.id}>{city.name}</option>)}
          </select>
          {fields.cityId && <span role="alert">{fields.cityId}</span>}
        </label>
        <label>Nhóm sở thích
          <select name="interestId" required defaultValue={item.interestId ?? ''}
            aria-invalid={!!fields.interestId}>
            <option value="" disabled>Chọn nhóm sở thích</option>
            {interests.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select>
          {fields.interestId && <span role="alert">{fields.interestId}</span>}
        </label>
        {input('visitMinutes', 'Thời lượng (phút)', 1)}
        {input('estimatedCostVnd', 'Phí tham quan (VND)', 0)}
      </>}
      <div className="catalog-actions">
        <button className="btn-primary" disabled={pending}>{pending ? 'Đang lưu…' : 'Lưu'}</button>
        <button type="button" className="btn-ghost" disabled={pending} onClick={onCancel}>Hủy</button>
      </div>
    </form>
  )
}
