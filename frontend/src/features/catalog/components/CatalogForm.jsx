import { useEffect } from 'react'
import FormField from '../../../shared/ui/FormField.jsx'
import styles from './Catalog.module.css'

export default function CatalogForm({ editor, cities, interests, error, pending, onSave, onCancel }) {
  const { resource, item } = editor
  const isCity = resource === 'cities'
  const isEditing = Boolean(item.id)
  const fields = error?.fields ?? {}

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !pending) {
        onCancel()
      }
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [pending, onCancel])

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

  const title = `${isEditing ? 'Chỉnh sửa' : 'Thêm'} ${isCity ? 'thành phố' : 'điểm tham quan'}`
  const subtitle = isCity
    ? 'Thành phố mới sẽ sẵn sàng để thêm điểm tham quan và lập lịch.'
    : 'Thông tin được dùng khi gợi ý lịch trình mới, không ảnh hưởng lịch đã lưu.'

  return (
    <div
      className={styles.modalBackdrop}
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget && !pending) onCancel()
      }}
    >
      <section
        className={`glass-panel ${styles.modalDialog}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="catalog-form-title"
      >
        <div className={styles.modalHeader}>
          <div>
            <span className="badge">{isCity ? 'Thành phố' : 'Điểm tham quan'}</span>
            <h2 id="catalog-form-title">{title}</h2>
            <p className={styles.modalSubtitle}>{subtitle}</p>
          </div>
          <button
            type="button"
            className="btn-ghost btn-sm"
            disabled={pending}
            onClick={onCancel}
            aria-label="Đóng biểu mẫu"
          >
            Đóng
          </button>
        </div>

        <form className="sign-in-form" onSubmit={submit} aria-busy={pending}>
          {error?.message && (
            <p className="alert alert-danger" role="alert">
              {error.message}
            </p>
          )}

          <FormField
            label={isCity ? 'Tên thành phố' : 'Tên điểm tham quan'}
            error={fields.name}
            errorId="catalog-name-error"
          >
            <input
              name="name"
              type="text"
              defaultValue={item.name ?? ''}
              required
              autoFocus
              placeholder={isCity ? 'Ví dụ: Đà Nẵng' : 'Ví dụ: Bà Nà Hills'}
              aria-invalid={Boolean(fields.name)}
              aria-describedby={fields.name ? 'catalog-name-error' : undefined}
            />
          </FormField>

          {!isCity && (
            <>
              <FormField label="Thành phố" error={fields.cityId} errorId="catalog-city-error">
                <select
                  name="cityId"
                  required
                  defaultValue={item.cityId ?? cities[0]?.id ?? ''}
                  aria-invalid={Boolean(fields.cityId)}
                  aria-describedby={fields.cityId ? 'catalog-city-error' : undefined}
                >
                  {cities.map((city) => (
                    <option key={city.id} value={city.id}>
                      {city.name}
                    </option>
                  ))}
                </select>
              </FormField>

              <FormField
                label="Nhóm sở thích"
                error={fields.interestId}
                errorId="catalog-interest-error"
              >
                <select
                  name="interestId"
                  defaultValue={item.interestId ?? ''}
                  required
                  aria-invalid={Boolean(fields.interestId)}
                  aria-describedby={fields.interestId ? 'catalog-interest-error' : undefined}
                >
                  <option value="" disabled>Chọn nhóm sở thích</option>
                  {interests.map((interest) => (
                    <option key={interest.id} value={interest.id}>
                      {interest.name}
                    </option>
                  ))}
                </select>
              </FormField>

              <div className={styles.formGridTwo}>
                <FormField
                  label="Thời lượng (phút)"
                  error={fields.visitMinutes}
                  errorId="catalog-minutes-error"
                >
                  <input
                    name="visitMinutes"
                    type="number"
                    min={1}
                    max={2147483647}
                    defaultValue={item.visitMinutes ?? ''}
                    required
                    placeholder="90"
                    aria-invalid={Boolean(fields.visitMinutes)}
                    aria-describedby={fields.visitMinutes ? 'catalog-minutes-error' : undefined}
                  />
                </FormField>

                <FormField
                  label="Chi phí dự kiến (VND)"
                  error={fields.estimatedCostVnd}
                  errorId="catalog-cost-error"
                >
                  <input
                    name="estimatedCostVnd"
                    type="number"
                    min={0}
                    max={2147483647}
                    defaultValue={item.estimatedCostVnd ?? ''}
                    required
                    placeholder="150000"
                    aria-invalid={Boolean(fields.estimatedCostVnd)}
                    aria-describedby={fields.estimatedCostVnd ? 'catalog-cost-error' : undefined}
                  />
                </FormField>
              </div>
            </>
          )}

          <div className={styles.modalActions}>
            <button type="button" className="btn-ghost" disabled={pending} onClick={onCancel}>
              Hủy
            </button>
            <button type="submit" className="btn-primary" disabled={pending}>
              {pending ? 'Đang lưu…' : isEditing ? 'Lưu thay đổi' : 'Tạo mới'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
