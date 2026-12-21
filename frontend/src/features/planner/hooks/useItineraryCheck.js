import { useEffect, useState } from 'react'
import { checkItinerary } from '../api/itineraryApi.js'

export function useItineraryCheck(fixture, days) {
  const [result, setResult] = useState(null)
  const [attempt, setAttempt] = useState(0)
  const visits = days.flatMap((day) => day.visits)
  const canCheck = visits.length > 0 && visits.every((visit) => visit.start !== '')

  useEffect(() => {
    if (!canCheck) return

    const controller = new AbortController()
    const timer = setTimeout(async () => {
      try {
        const violations = await checkItinerary(fixture, days, controller.signal)
        if (!controller.signal.aborted) setResult({ days, attempt, status: 'ready', violations })
      } catch {
        if (!controller.signal.aborted) setResult({ days, attempt, status: 'error' })
      }
    }, 300)

    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [fixture, days, canCheck, attempt])

  if (visits.length === 0) return { status: 'empty' }
  if (!canCheck) return { status: 'incomplete' }
  if (result?.days !== days || result.attempt !== attempt) return { status: 'checking' }
  return { ...result, retry: () => setAttempt((previous) => previous + 1) }
}
