const dayMilliseconds = 86_400_000
const isoDate = /^\d{4}-\d{2}-\d{2}$/
const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium', timeZone: 'UTC' })

function dateValue(date) {
  return isoDate.test(date) ? Date.parse(date + 'T00:00:00Z') : NaN
}

export function dayCount(start, end) {
  const result = (dateValue(end) - dateValue(start)) / dayMilliseconds + 1
  return Number.isFinite(result) && result > 0 ? result : 0
}

export function dateAt(start, index) {
  const value = dateValue(start)
  return Number.isNaN(value) ? '' : new Date(value + index * dayMilliseconds).toISOString().slice(0, 10)
}

export function displayDate(date) {
  const value = dateValue(date)
  return Number.isNaN(value) ? date : dateFormat.format(value)
}

export const moneyFormat = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })
