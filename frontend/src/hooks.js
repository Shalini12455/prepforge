import { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'

/** Loads data from the API and exposes loading and error state. */
export function useApi(path) {
  const [state, setState] = useState({ data: null, error: '', loading: true })

  const reload = useCallback(async () => {
    try {
      setState({ data: await api(path), error: '', loading: false })
    } catch (e) {
      setState((s) => ({ ...s, error: e.message, loading: false }))
    }
  }, [path])

  useEffect(() => {
    setState({ data: null, error: '', loading: true })
    reload()
  }, [reload])

  return { ...state, reload, setData: (data) => setState({ data, error: '', loading: false }) }
}

/** localStorage that never throws (private windows can block it). */
export const storage = {
  get(key) {
    try { return localStorage.getItem(key) } catch { return null }
  },
  set(key, value) {
    try { localStorage.setItem(key, value) } catch { /* ignore */ }
  },
}
