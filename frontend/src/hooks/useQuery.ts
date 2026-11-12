import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../api/client'

interface State<T> {
  data: T | null
  error: string | null
  loading: boolean
}

/**
 * Busca dados quando `key` muda e expõe `reload()`.
 * `load` fica numa ref para que a função não precise ser memoizada pelo chamador.
 */
export function useQuery<T>(load: () => Promise<T>, key: string | number) {
  const [state, setState] = useState<State<T>>({
    data: null,
    error: null,
    loading: true,
  })
  const [tick, setTick] = useState(0)
  const loadRef = useRef(load)

  useEffect(() => {
    loadRef.current = load
  })

  useEffect(() => {
    let alive = true
    loadRef
      .current()
      .then((data) => {
        if (alive) setState({ data, error: null, loading: false })
      })
      .catch((e: unknown) => {
        if (alive)
          setState((s) => ({ ...s, error: errorMessage(e), loading: false }))
      })
    return () => {
      alive = false
    }
  }, [key, tick])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  return { ...state, reload }
}