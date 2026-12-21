const STATUS_META = {
  CONFIRMED: {
    label: 'Đã xác nhận',
    badgeClass: 'badge badge-success',
    kind: 'confirmed',
  },
  DRAFT: {
    label: 'Bản nháp',
    badgeClass: 'badge badge-warning',
    kind: 'draft',
  },
  SUMMARY: {
    label: 'Chỉ có bản tóm tắt',
    badgeClass: 'badge badge-neutral',
    kind: 'summary',
  },
}

export function describeTripStatus(trip) {
  if (trip?.status && STATUS_META[trip.status]) {
    return STATUS_META[trip.status]
  }
  return trip?.editable ? STATUS_META.DRAFT : STATUS_META.SUMMARY
}
