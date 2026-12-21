import assert from 'node:assert/strict'
import { test } from 'node:test'
import { applyTripPrefill } from './tripPrefill.js'

const options = { cities: [
  { id: 'hue', departurePoints: [{ id: 'hue-station' }] },
  { id: 'danang', departurePoints: [{ id: 'da-nang-station' }] },
], interests: [{ id: 'culture' }, { id: 'food' }] }
const form = {
  cityId: 'hue', startDate: '2027-06-02', endDate: '2027-06-02', budgetVnd: '300000',
  days: [{ departurePointId: 'hue-station', startTime: '08:00', endTime: '12:00' }], interests: { food: '3' },
}

test('applies only selected valid AI values and preserves other manually entered fields', () => {
  const proposal = { cityId: 'hue', startDate: null, endDate: null, budgetVnd: 800000,
    days: [], interests: [{ id: 'culture', weight: null }] }
  const approved = applyTripPrefill(form, proposal, options)
  assert.deepEqual(approved, { ...form, budgetVnd: '800000', interests: { food: '3', culture: '' } })
  assert.equal(form.budgetVnd, '300000')
  assert.deepEqual(form.interests, { food: '3' })
})

test('accepts zero budget and removes incompatible departure point when city changes', () => {
  const proposal = { cityId: 'danang', startDate: null, endDate: null, budgetVnd: 0, days: [], interests: [] }
  const approved = applyTripPrefill(form, proposal, options)
  assert.equal(approved.budgetVnd, '0')
  assert.equal(approved.cityId, 'danang')
  assert.deepEqual(approved.days, [{ ...form.days[0], departurePointId: '' }])
})

test('maps existing and proposed daily fields by calendar date when dates change', () => {
  const proposal = { cityId: 'hue', startDate: '2027-06-01', endDate: '2027-06-02', budgetVnd: null,
    days: [{ date: '2027-06-01', departurePointId: 'hue-station', startTime: '09:00', endTime: null }], interests: [] }
  const approved = applyTripPrefill(form, proposal, options)
  assert.deepEqual(approved.days, [{ departurePointId: 'hue-station', startTime: '09:00', endTime: '' }, form.days[0]])
})
