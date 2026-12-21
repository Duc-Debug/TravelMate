import { useCallback } from 'react'
import { useAsyncResource } from '../../../shared/hooks/useAsyncResource.js'
import AsyncState from '../../../shared/ui/AsyncState.jsx'
import { generateSavedItinerary } from '../api/itineraryGenerationApi.js'
import { summarizeGeneratedDay, summarizeGeneratedItinerary } from '../model/generatedItinerary.js'
import { describeViolation, formatDay, formatVnd } from '../model/itineraryWarnings.js'
import ItinerarySummary from './ItinerarySummary.jsx'
import styles from './ItineraryEditor.module.css'

function GeneratedDay({ day, names }) {
  const summary = summarizeGeneratedDay(day)
  const name = id => names[id] ?? id
  return (
    <section className={`glass-panel ${styles.day}`} aria-labelledby={`generated-day-${day.date}`}>
      <div>
        <h2 id={`generated-day-${day.date}`}>{formatDay(day.date)}</h2>
        <p className={styles.muted}>{name(day.startPointId)} · {day.start}–{day.end}</p>
      </div>
      <p className={styles.daySummary}>
        {summary.visitCount} lượt · Đi {summary.travelMinutes} phút · Chờ {summary.waitingMinutes} phút ·
        {' '}Tham quan {summary.visitMinutes} phút · Phí ngày {formatVnd(summary.totalCostVnd)}
      </p>
      {day.visits.length === 0 ? (
        <p className="alert alert-info">Không xếp được lượt tham quan phù hợp với thời gian, ngân sách và chặng đi hiện có.</p>
      ) : (
        <ol className={styles.visits}>
          {day.visits.map((visit, index) => (
            <li className={styles.visit} key={visit.attractionId}>
              <div className={styles.dayHeader}>
                <h3>{index + 1}. {name(visit.attractionId)}</h3>
                <strong>{visit.start}–{visit.end}</strong>
              </div>
              <p>{name(visit.from)} → {name(visit.attractionId)} · {visit.travelMinutes} phút</p>
              <p className={styles.muted}>Chờ {visit.waitingMinutes} phút · Phí {formatVnd(visit.feeVnd)}</p>
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}

export default function GeneratedItinerary({ tripId, onBack, onSessionEnded }) {
  const fetchPlan = useCallback(signal => generateSavedItinerary(tripId, signal), [tripId])
  const { data, status, retry } = useAsyncResource(fetchPlan, { initialData: null, onUnauthorized: onSessionEnded })
  return (
    <section className={styles.editor} aria-labelledby="generated-itinerary-title">
      <header className={styles.header}>
        <button type="button" className="btn-ghost" onClick={onBack}>← Yêu cầu chuyến</button>
        <h1 id="generated-itinerary-title">Lịch trình đề xuất</h1>
        {data && <p>{data.cityName} · Ngân sách {formatVnd(data.budgetVnd)}</p>}
        <p className={styles.muted}>Lịch dựa trên giờ mở cửa và các chặng di chuyển đã khai báo trong danh mục.</p>
      </header>
      <AsyncState status={status} isEmpty={!data} loadingMessage="Đang sinh lịch trình…"
        errorMessage="Không thể sinh lịch trình. Vui lòng thử lại." emptyMessage="Chưa có kết quả." onRetry={retry}>
        {data && (
          <>
            <div className={`alert ${data.canConfirm ? 'alert-success' : 'alert-warning'}`} role="status">
              {data.canConfirm ? 'Lịch khả thi · 0 vi phạm.' : 'Chưa thể xác nhận lịch vì không có lượt tham quan hoặc còn vi phạm.'}
            </div>
            <div className={styles.layout}>
              <div className={styles.days}>
                {data.days.map(day => <GeneratedDay day={day} names={data.names} key={day.date} />)}
              </div>
              <div className={styles.sidebar}>
                <ItinerarySummary summary={summarizeGeneratedItinerary(data)} />
                <aside className={`glass-panel ${styles.results}`} aria-labelledby="generation-check-title">
                  <h2 id="generation-check-title">Kiểm tra lịch</h2>
                  {data.violations.length === 0 ? <p>Không phát hiện vi phạm.</p> : (
                    <ul className={styles.warnings}>
                      {data.violations.map((violation, index) => (
                        <li key={index}>{describeViolation(violation, data.names)}</li>
                      ))}
                    </ul>
                  )}
                </aside>
              </div>
            </div>
          </>
        )}
      </AsyncState>
    </section>
  )
}
