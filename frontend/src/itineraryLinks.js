const storageKey = 'travelmate.saved-itineraries'

export function readItineraryLinks() {
  try {
    const links = JSON.parse(window.localStorage.getItem(storageKey) ?? '[]')
    return Array.isArray(links)
      ? links.filter((link) => typeof link?.id === 'string' && typeof link.title === 'string')
      : []
  } catch {
    return []
  }
}

export function rememberItinerary({ id, title }) {
  try {
    const links = readItineraryLinks().filter((link) => link.id !== id)
    window.localStorage.setItem(storageKey, JSON.stringify([{ id, title }, ...links]))
  } catch {
    // The itinerary can still be reopened via its URL when storage is unavailable.
  }
}
