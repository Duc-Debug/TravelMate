const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
const date = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'full', timeZone: 'UTC' })

export function formatVnd(amount) {
  return currency.format(amount)
}

export function formatDay(value) {
  return date.format(new Date(value))
}

export function describeViolation(violation, names) {
  const { code, attractionId, from, to, minutesShort, amountOverVnd } = violation
  const point = (id) => names[id] ?? id
  const attraction = point(attractionId)

  switch (code) {
    case 'INACTIVE_ATTRACTION': return `${attraction} hiện ngừng hoạt động.`
    case 'DUPLICATE_VISIT': return `${attraction} đã có trong lịch trình.`
    case 'MISSING_TRAVEL_LEG': return `Chưa có thời gian di chuyển từ ${point(from)} đến ${point(to)}.`
    case 'INSUFFICIENT_TRAVEL_TIME':
      return `Thiếu ${minutesShort} phút để đi từ ${point(from)} đến ${point(to)}.`
    case 'OVERLAPPING_VISITS': return `Lượt tham quan ${attraction} trùng giờ với một lượt trước đó.`
    case 'OPENING_HOURS': return `Lượt tham quan ${attraction} nằm ngoài giờ mở cửa.`
    case 'DAY_LIMIT': return 'Lịch trình vượt khung giờ của ngày.'
    case 'BUDGET': return `Lịch trình vượt ngân sách ${formatVnd(amountOverVnd)}.`
    default: return 'Lịch trình có ràng buộc chưa được đáp ứng.'
  }
}
