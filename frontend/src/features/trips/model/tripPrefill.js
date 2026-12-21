import { dateAt, dayCount } from './requirementsDates.js'

export function applyTripPrefill(current, proposal, options) {
  const cityId = options.cities.some(city => city.id === proposal.cityId) ? proposal.cityId : current.cityId
  const startDate = proposal.startDate ?? current.startDate
  const endDate = proposal.endDate ?? current.endDate
  const city = options.cities.find(item => item.id === cityId)
  const pointIds = new Set(city?.departurePoints.map(point => point.id) ?? [])
  const interests = { ...current.interests }
  const days = []

  current.days.forEach((day, index) => {
    const date = dateAt(current.startDate, index)
    const target = current.startDate && startDate !== current.startDate ? dayCount(startDate, date) - 1 : index
    if (target < 0) return
    days[target] = { ...day, departurePointId: pointIds.has(day.departurePointId) ? day.departurePointId : '' }
  })

  for (const day of proposal.days) {
    const index = dayCount(startDate, day.date) - 1
    if (index < 0 || (endDate && day.date > endDate)) continue
    const previous = days[index] ?? { departurePointId: '', startTime: '', endTime: '' }
    days[index] = {
      departurePointId: pointIds.has(day.departurePointId) ? day.departurePointId : previous.departurePointId,
      startTime: day.startTime ?? previous.startTime,
      endTime: day.endTime ?? previous.endTime,
    }
  }

  for (const interest of proposal.interests) {
    if (!options.interests.some(item => item.id === interest.id)) continue
    interests[interest.id] = interest.weight == null ? interests[interest.id] ?? '' : String(interest.weight)
  }

  return {
    ...current, cityId, startDate, endDate, days, interests,
    budgetVnd: proposal.budgetVnd == null ? current.budgetVnd : String(proposal.budgetVnd),
  }
}
