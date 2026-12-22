import { previewItinerary } from '../api/itineraryApi.js'

export class PreviewError extends Error {}

export async function createPreview({ tripId, days, attractions }, revision, signal) {
  const generated = await previewItinerary(tripId, revision, signal)
  if (generated.empty || !generated.days.some(day => day?.visits?.length)) {
    throw new PreviewError('Không xếp được lượt tham quan nào trong thời gian và ngân sách đã lưu.')
  }
  if (!generated.feasible || !generated.canConfirm || !Array.isArray(generated.violations) ||
      generated.violations.length || generated.days.length !== days.length) {
    throw new PreviewError('Phương án mới chưa hợp lệ.')
  }
  const active = new Set(attractions.filter(item => item.active).map(item => item.id))
  return days.map(day => {
    const candidate = generated.days.find(item => item?.date === day.date)
    if (!Array.isArray(candidate?.visits) || candidate.visits.some(visit =>
      !active.has(visit?.attractionId) || typeof visit.start !== 'string' || typeof visit.end !== 'string')) {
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
}
