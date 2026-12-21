import { useEffect, useState } from 'react'
import { checkItinerary } from '../api/itineraryApi.js'

export function useItineraryCheck(tripId, revision, days, onSessionEnded) {
  const [result, setResult] = useState(null)
  const [attempt, setAttempt] = useState(0)
  const visits = days.flatMap((day) => day.visits)
  const canCheck = visits.length > 0 && visits.every((visit) => visit.start !== '')

  useEffect(() => {
    if (!canCheck) return

    const controller = new AbortController()
    const timer = setTimeout(async () => {
      try {
        const violations = await checkItinerary(tripId, revision, days, controller.signal)
        if (!controller.signal.aborted) setResult({ days, revision, attempt, status: 'ready', violations })
      } catch (error) {
        if (controller.signal.aborted) return
        if (error.status === 401) return onSessionEnded()
        setResult({ days, revision, attempt, status: 'error', message: error.status === 409 ? error.message : null })
      }
    }, 300)

    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [tripId, revision, days, canCheck, attempt, onSessionEnded])

  if (visits.length === 0) return { status: 'empty' }
  if (!canCheck) return { status: 'incomplete' }
  if (result?.days !== days || result.revision !== revision || result.attempt !== attempt) return { status: 'checking' }
  return { ...result, retry: () => setAttempt((previous) => previous + 1) }
}
