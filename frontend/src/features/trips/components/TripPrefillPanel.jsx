import { useEffect, useRef, useState } from 'react'
import { prefillTripRequirements } from '../api/tripPrefillApi.js'
import { displayDate, moneyFormat } from '../model/requirementsDates.js'
import styles from './TripRequirements.module.css'

function ProposalPreview({ proposal, options }) {
  const city = options.cities.find(item => item.id === proposal.cityId)
  const missing = 'Cần nhập tay'
  return (
    <section className="stack" aria-labelledby="prefill-preview-title">
      <h3 id="prefill-preview-title">Xem trước đề xuất AI</h3>
      <p className={styles.prefillHint}>Kiểm tra các giá trị trước khi áp dụng. Bạn có thể sửa lại trong biểu mẫu.</p>
      <dl className={styles.prefillPreview}>
        <div><dt>Thành phố</dt><dd>{city?.name ?? missing}</dd></div>
        <div><dt>Ngày bắt đầu</dt><dd>{proposal.startDate ? displayDate(proposal.startDate) : missing}</dd></div>
        <div><dt>Ngày kết thúc</dt><dd>{proposal.endDate ? displayDate(proposal.endDate) : missing}</dd></div>
        <div><dt>Ngân sách</dt><dd>{proposal.budgetVnd == null ? missing : moneyFormat.format(proposal.budgetVnd)}</dd></div>
        <div><dt>Sở thích</dt><dd>{proposal.interests.length === 0 ? missing : proposal.interests.map(interest => {
          const name = options.interests.find(item => item.id === interest.id)?.name ?? interest.id
          return `${name} (${interest.weight ?? 'chưa có trọng số'})`
        }).join(', ')}</dd></div>
      </dl>
      {proposal.days.length > 0 && (
        <ul className="stack">
          {proposal.days.map(day => (
            <li key={day.date}>{displayDate(day.date)} · {city?.departurePoints.find(point => point.id === day.departurePointId)?.name ?? missing}
              {' · '}{day.startTime ?? missing} – {day.endTime ?? missing}</li>
          ))}
        </ul>
      )}
      {Object.keys(proposal.issues).length > 0 && (
        <div className="alert alert-warning" role="status">
          <strong>Cần kiểm tra hoặc bổ sung</strong>
          <ul className={styles.prefillIssues}>
            {Object.entries(proposal.issues).map(([field, message]) => <li key={field}>{message}</li>)}
          </ul>
        </div>
      )}
    </section>
  )
}

export default function TripPrefillPanel({ options, onApply, onSessionEnded, disabled }) {
  const [description, setDescription] = useState('')
  const [proposal, setProposal] = useState(null)
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [applied, setApplied] = useState(false)
  const activeRequest = useRef(null)

  useEffect(() => () => activeRequest.current?.abort(), [])

  async function analyze() {
    if (!description.trim() || pending || disabled) return
    const controller = new AbortController()
    activeRequest.current = controller
    setPending(true)
    setProposal(null)
    setApplied(false)
    setError('')
    try {
      const result = await prefillTripRequirements(description.trim(), controller.signal)
      if (!controller.signal.aborted) setProposal(result)
    } catch (failure) {
      if (controller.signal.aborted) return
      if (failure.status === 401) onSessionEnded()
      else setError(failure.message || 'Không thể phân tích yêu cầu. Bạn có thể tiếp tục nhập tay.')
    } finally {
      if (!controller.signal.aborted) setPending(false)
    }
  }

  function apply() {
    onApply(proposal)
    setProposal(null)
    setApplied(true)
  }

  return (
    <section className="glass-panel stack" aria-labelledby="trip-prefill-title" aria-busy={pending}>
      <h2 id="trip-prefill-title">Điền trước bằng AI</h2>
      <label className="stack" htmlFor="trip-prefill-description">
        Mô tả chuyến đi bằng tiếng Việt
        <textarea id="trip-prefill-description" rows={3} maxLength={4000} value={description}
          placeholder="Đi Huế ngày 02/06/2027 với 800 nghìn, thích văn hóa"
          disabled={pending || disabled} onChange={event => {
            setDescription(event.target.value)
            setProposal(null)
            setApplied(false)
            setError('')
          }} />
      </label>
      <div><button className="btn-secondary" type="button" disabled={!description.trim() || pending || disabled}
        onClick={analyze}>{pending ? 'Đang phân tích…' : 'Phân tích bằng AI'}</button></div>
      {error && <p className="alert alert-danger" role="alert">{error} Biểu mẫu vẫn có thể nhập tay.</p>}
      {proposal && <>
        <ProposalPreview proposal={proposal} options={options} />
        <div className={styles.actions}>
          <button type="button" className="btn-primary" onClick={apply} disabled={disabled}>Áp dụng đề xuất</button>
          <button type="button" className="btn-secondary" onClick={() => setProposal(null)}>Hủy đề xuất</button>
        </div>
      </>}
      {applied && <p className="alert alert-info" role="status">Đã áp dụng đề xuất. Kiểm tra, bổ sung và chỉnh sửa biểu mẫu trước khi lưu chuyến.</p>}
    </section>
  )
}
