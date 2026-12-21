const AVAILABLE_INTERESTS = ['Biển', 'Văn hóa', 'Thiên nhiên', 'Ẩm thực']
const WEIGHT_VALUES = [1, 2, 3, 4, 5]

export default function PreferenceControls({
  city,
  budgetVnd,
  weights,
  pending,
  error,
  onCityChange,
  onBudgetChange,
  onToggleInterest,
  onWeightChange,
  onSubmit,
}) {
  const selectedCount = Object.keys(weights).length

  return (
    <form className="glass-panel rec-controls" onSubmit={onSubmit} aria-busy={pending}>
      <div className="rec-controls-row">
        <div className="rec-field">
          <label htmlFor="rec-city">Thành phố</label>
          <input
            id="rec-city"
            type="text"
            required
            value={city}
            onChange={(event) => onCityChange(event.target.value)}
            placeholder="Đà Nẵng"
            maxLength={80}
            aria-invalid={Boolean(error?.fields?.city)}
            aria-describedby={error?.fields?.city ? 'rec-city-error' : undefined}
          />
          {error?.fields?.city && (
            <span id="rec-city-error" className="field-error" role="alert">
              {error.fields.city}
            </span>
          )}
        </div>
        <div className="rec-field">
          <label htmlFor="rec-budget">Ngân sách toàn chuyến (VND)</label>
          <input
            id="rec-budget"
            type="number"
            min={0}
            step={1}
            inputMode="numeric"
            value={budgetVnd}
            onChange={(event) => onBudgetChange(event.target.value)}
            aria-invalid={Boolean(error?.fields?.budgetVnd)}
            aria-describedby={error?.fields?.budgetVnd ? 'rec-budget-error' : undefined}
          />
          {error?.fields?.budgetVnd && (
            <span id="rec-budget-error" className="field-error" role="alert">
              {error.fields.budgetVnd}
            </span>
          )}
        </div>
        <div className="rec-submit-wrap">
          <button
            type="submit"
            className="btn-primary rec-submit-btn"
            disabled={pending || selectedCount === 0}
          >
            {pending ? 'Đang xếp hạng…' : 'Cập nhật gợi ý'}
          </button>
        </div>
      </div>

      <fieldset className="rec-interests">
        <legend>Sở thích và mức ưu tiên (1–5)</legend>
        {error?.fields?.preferences && (
          <p className="field-error" role="alert">{error.fields.preferences}</p>
        )}
        <div className="rec-interest-grid">
          {AVAILABLE_INTERESTS.map((interest) => {
            const active = Object.hasOwn(weights, interest)
            const weight = weights[interest] ?? 3
            return (
              <div
                key={interest}
                className={`rec-interest-item ${active ? 'rec-interest-item-active' : ''}`}
              >
                <label className="rec-interest-toggle">
                  <input
                    type="checkbox"
                    checked={active}
                    onChange={() => onToggleInterest(interest)}
                  />
                  <span>{interest}</span>
                </label>
                {active && (
                  <div className="rec-weight-control">
                    <label htmlFor={`weight-${interest}`}>Trọng số</label>
                    <select
                      id={`weight-${interest}`}
                      value={weight}
                      onChange={(event) => onWeightChange(interest, Number(event.target.value))}
                    >
                      {WEIGHT_VALUES.map((value) => (
                        <option key={value} value={value}>{value}</option>
                      ))}
                    </select>
                  </div>
                )}
              </div>
            )
          })}
        </div>
        {selectedCount === 0 && (
          <p className="rec-hint" role="status">Chọn ít nhất một nhóm sở thích để xếp hạng điểm tham quan.</p>
        )}
      </fieldset>
    </form>
  )
}
