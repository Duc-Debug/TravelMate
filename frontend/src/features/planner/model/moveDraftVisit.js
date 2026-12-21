export function moveDraftVisit(days, sourceDate, visitKey, destinationDate) {
  if (sourceDate === destinationDate) return days

  const source = days.find((day) => day.date === sourceDate)
  const destination = days.find((day) => day.date === destinationDate)
  const visit = source?.visits.find(({ key }) => key === visitKey)
  if (!visit || !destination) return days

  return days.map((day) => {
    if (day === source) return updatedDay(day, day.visits.filter(({ key }) => key !== visitKey))
    if (day === destination) return updatedDay(day, [...day.visits, visit])
    return day
  })
}

function updatedDay(day, visits) {
  return {
    ...day,
    emptyReason: undefined,
    visits: visits.map(({ key, attractionId, start }) => ({ key, attractionId, start })),
  }
}
