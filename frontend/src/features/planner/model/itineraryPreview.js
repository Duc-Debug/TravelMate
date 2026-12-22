import { rankTrip } from '../../recommendations/api/recommendationsApi.js'
import { getTripOptions, getTripRequirements } from '../../trips/api/tripRequirementsApi.js'
import { checkItinerary, generateItinerary } from '../api/itineraryApi.js'

export class PreviewError extends Error {}

export async function createPreview(itinerary, requirementId, revision, signal) {
  const { tripId, budgetVnd, days, attractions, travelLegs } = itinerary
  const [trip, options] = await Promise.all([
    getTripRequirements(requirementId, signal), getTripOptions(signal),
  ])
  if (trip.itineraryId !== tripId || trip.itineraryRevision !== revision || trip.budgetVnd !== budgetVnd) {
    throw new PreviewError('Yêu cầu chuyến đã thay đổi. Vui lòng mở lại lịch trình.')
  }
  const labels = new Map(options.interests.map(({ id, name }) => [id, name]))
  const ranking = await rankTrip(trip, labels, signal)
  const active = new Set(attractions.filter(item => item.active).map(item => item.id))
  const ids = ranking.items.map(item => item.id).filter(id => active.has(id))
  if (!ids.length) throw new PreviewError('Không có điểm phù hợp với yêu cầu đã lưu.')

  const fixture = { trip: { startPointId: days[0].startPointId, budgetVnd, days }, attractions, travelLegs }
  const generated = await generateItinerary(fixture, ids, signal)
  if (generated.empty || !generated.days.some(day => day.visits.length)) {
    throw new PreviewError('Không xếp được lượt tham quan nào trong thời gian và ngân sách đã lưu.')
  }
  if (!generated.feasible || !generated.canConfirm || generated.violations.length || generated.days.length !== days.length) {
    throw new PreviewError('Phương án mới chưa hợp lệ.')
  }
  const preview = days.map(day => {
    const candidate = generated.days.find(item => item.date === day.date)
    if (!candidate || candidate.visits.some(visit => !ids.includes(visit.attractionId))) {
      throw new PreviewError('Phương án mới không khớp yêu cầu đã lưu.')
    }
    return {
      ...day,
      emptyReason: candidate.emptyReason,
      visits: candidate.visits.map((visit, index) => ({
        ...visit, key: `${day.date}-preview-${index}`, start: visit.start.slice(0, 5), end: visit.end.slice(0, 5),
      })),
    }
  })
  const violations = await checkItinerary(tripId, revision, preview, signal)
  if (violations.length) throw new PreviewError('Phương án mới vi phạm điều kiện của chuyến đi.')
  return preview
}
