import assert from 'node:assert/strict'
import test from 'node:test'
import { describeTripStatus } from './tripStatus.js'

test('describeTripStatus maps CONFIRMED, DRAFT, and SUMMARY states', () => {
  assert.deepEqual(describeTripStatus({ status: 'CONFIRMED', editable: true }), {
    label: 'Đã xác nhận',
    badgeClass: 'badge badge-success',
    kind: 'confirmed',
  })
  assert.deepEqual(describeTripStatus({ status: 'DRAFT', editable: true }), {
    label: 'Bản nháp',
    badgeClass: 'badge badge-warning',
    kind: 'draft',
  })
  assert.deepEqual(describeTripStatus({ status: 'SUMMARY', editable: false }), {
    label: 'Chỉ có bản tóm tắt',
    badgeClass: 'badge badge-neutral',
    kind: 'summary',
  })
})

test('describeTripStatus falls back using editable flag when status is missing', () => {
  assert.equal(describeTripStatus({ editable: true }).kind, 'draft')
  assert.equal(describeTripStatus({ editable: false }).kind, 'summary')
})
