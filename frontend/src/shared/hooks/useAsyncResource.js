import { useCallback, useEffect, useState } from 'react'

export function useAsyncResource(fetcher, { initialData = [], onUnauthorized } = {}) {
  const [attempt, setAttempt] = useState(0)
  const [state, setState] = useState({ status: 'loading', data: initialData })

  useEffect(() => {
    const controller = new AbortController()
    fetcher(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) {
          setState({ status: 'ready', data })
        }
      })
      .catch((error) => {
        if (controller.signal.aborted) return
        if (error?.status === 401 && onUnauthorized) {
          onUnauthorized()
        } else {
          setState({ status: 'error', data: initialData })
        }
      })
    return () => controller.abort()
  }, [attempt, fetcher, initialData, onUnauthorized])

  const retry = useCallback(() => {
    setState({ status: 'loading', data: initialData })
    setAttempt((previous) => previous + 1)
  }, [initialData])

  return { status: state.status, data: state.data, retry }
}
