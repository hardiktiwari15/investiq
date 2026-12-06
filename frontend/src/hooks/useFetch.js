import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../utils/format'

/** Runs an async loader on mount (and when deps change) and exposes loading / error / reload. */
export default function useFetch(loader, deps = []) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const alive = useRef(true)

  const run = useCallback(() => {
    setLoading(true)
    setError(null)
    return loader()
      .then((d) => alive.current && setData(d))
      .catch((e) => alive.current && setError(errorMessage(e)))
      .finally(() => alive.current && setLoading(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  useEffect(() => {
    alive.current = true
    run()
    return () => {
      alive.current = false
    }
  }, [run])

  return { data, loading, error, reload: run, setData }
}
