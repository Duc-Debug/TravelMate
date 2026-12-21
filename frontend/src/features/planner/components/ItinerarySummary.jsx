import { formatVnd } from '../model/itineraryWarnings.js'
import styles from './ItineraryEditor.module.css'

export default function ItinerarySummary({ summary }) {
  const {
    totalVisitCount,
    totalTravelMinutes,
    totalWaitingMinutes,
    totalVisitMinutes,
    totalCostVnd,
    budgetVnd,
    remainingBudgetVnd,
    overBudgetVnd,
    isOverBudget,
    missingTravelLegs,
    hasIncompleteTime,
    costScopeNote,
  } = summary

  const budgetMessage = isOverBudget
    ? `Vượt ngân sách ${formatVnd(overBudgetVnd)}`
    : remainingBudgetVnd === 0
      ? 'Vừa đủ ngân sách'
      : `Còn lại ${formatVnd(remainingBudgetVnd)}`

  return (
    <aside className={`glass-panel ${styles.results}`} aria-labelledby="itinerary-summary-title">
      <h2 id="itinerary-summary-title">Tổng hợp thời gian &amp; chi phí</h2>
      <div className={styles.resultBody} aria-live="polite" aria-atomic="true">
        <dl className={styles.summaryGrid}>
          <div className={styles.summaryStat}>
            <dt>Số lượt</dt>
            <dd>{totalVisitCount}</dd>
          </div>
          <div className={styles.summaryStat}>
            <dt>Di chuyển</dt>
            <dd>{totalTravelMinutes} phút</dd>
          </div>
          <div className={styles.summaryStat}>
            <dt>Chờ</dt>
            <dd>{totalWaitingMinutes} phút</dd>
          </div>
          <div className={styles.summaryStat}>
            <dt>Tham quan</dt>
            <dd>{totalVisitMinutes} phút</dd>
          </div>
        </dl>

        <dl className={styles.costBreakdown}>
          <div>
            <dt>Tổng phí tham quan</dt>
            <dd>{formatVnd(totalCostVnd)}</dd>
          </div>
          <div>
            <dt>Ngân sách toàn chuyến</dt>
            <dd>{formatVnd(budgetVnd)}</dd>
          </div>
        </dl>

        <p className={`alert ${isOverBudget ? 'alert-warning' : 'alert-success'}`}>
          {budgetMessage}
        </p>

        {hasIncompleteTime && (
          <p className="alert alert-info">
            Một số lượt chưa có giờ bắt đầu; thời gian chờ chưa được tính đủ.
          </p>
        )}

        {missingTravelLegs > 0 && (
          <p className="alert alert-warning">
            Thiếu dữ liệu cho {missingTravelLegs} chặng di chuyển; tổng phút đi chỉ tính các chặng đã có.
          </p>
        )}

        <p className={styles.muted}>{costScopeNote}</p>
      </div>
    </aside>
  )
}
