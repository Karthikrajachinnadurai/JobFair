import { useCallback, useEffect, useRef, useState } from 'react'

/**
 * Loads data with an async function and reloads when deps change.
 * Returns { data, error, loading, reload }.
 */
export function useLoad(fn, deps = [], { refreshMs } = {}) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const fnRef = useRef(fn)
  fnRef.current = fn

  const reload = useCallback(async (quiet = false) => {
    if (!quiet) setLoading(true)
    try {
      const result = await fnRef.current()
      setData(result)
      setError(null)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    reload()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  useEffect(() => {
    if (!refreshMs) return undefined
    const t = setInterval(() => reload(true), refreshMs)
    return () => clearInterval(t)
  }, [refreshMs, reload])

  return { data, error, loading, reload }
}
