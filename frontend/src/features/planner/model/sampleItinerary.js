const firstDay = '2027-06-07'
const secondDay = '2027-06-08'

export const attractionNames = {
  hotel: 'Khách sạn',
  museum: 'Bảo tàng Điêu khắc Chăm',
  market: 'Chợ Hàn',
  mountain: 'Ngũ Hành Sơn',
}

export const sampleFixture = {
  fixtureVersion: 1,
  scenarioId: 'WEB-DEMO',
  trip: {
    startPointId: 'hotel',
    budgetVnd: 100000,
    interests: { culture: 5 },
    days: [
      { date: firstDay, start: '08:30', end: '17:00' },
      { date: secondDay, start: '08:30', end: '17:00' },
    ],
  },
  attractions: [
    {
      id: 'museum', interest: 'culture', active: true, feeVnd: 60000, visitMinutes: 45,
      openingWindowsByDate: { [firstDay]: [['08:00', '17:00']], [secondDay]: [['08:00', '17:00']] },
    },
    {
      id: 'market', interest: 'culture', active: true, feeVnd: 0, visitMinutes: 45,
      openingWindowsByDate: { [firstDay]: [['08:00', '18:00']], [secondDay]: [['08:00', '18:00']] },
    },
    {
      id: 'mountain', interest: 'culture', active: true, feeVnd: 50000, visitMinutes: 60,
      openingWindowsByDate: { [firstDay]: [['08:00', '16:30']], [secondDay]: [['08:00', '16:30']] },
    },
  ],
  travelLegs: [
    { from: 'hotel', to: 'museum', minutes: 15 },
    { from: 'hotel', to: 'market', minutes: 15 },
    { from: 'hotel', to: 'mountain', minutes: 25 },
    { from: 'museum', to: 'market', minutes: 10 },
    { from: 'museum', to: 'mountain', minutes: 25 },
    { from: 'market', to: 'museum', minutes: 10 },
    { from: 'market', to: 'mountain', minutes: 25 },
    { from: 'mountain', to: 'museum', minutes: 25 },
    { from: 'mountain', to: 'market', minutes: 25 },
  ],
}

export function createSampleDays() {
  return sampleFixture.trip.days.map((day, index) => ({
    ...day,
    visits: index === 0 ? [
      { key: 'museum', attractionId: 'museum', start: '09:00' },
      { key: 'market', attractionId: 'market', start: '10:15' },
    ] : [],
  }))
}
