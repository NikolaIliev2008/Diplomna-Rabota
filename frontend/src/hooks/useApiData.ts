import { useEffect, useState } from 'react'
import { isUnauthorized, messageOf } from '../api'

type Loaded<T> = { key: string; data: T; error: null } | { key: string; data: null; error: string }

export interface ApiData<T> {
  data: T | null
  error: string | null
}

export function useApiData<T>(
  key: string | null,
  load: (key: string) => Promise<T>,
  onSessionExpired: () => void,
): ApiData<T> {
  const [loaded, setLoaded] = useState<Loaded<T> | null>(null)

  useEffect(() => {
    if (key === null) {
      return
    }
    let current = true
    load(key)
      .then((data) => {
        if (current) {
          setLoaded({ key, data, error: null })
        }
      })
      .catch((failure: unknown) => {
        if (!current) {
          return
        }
        if (isUnauthorized(failure)) {
          onSessionExpired()
          return
        }
        setLoaded({ key, data: null, error: messageOf(failure, 'Could not load the data') })
      })
    return () => {
      current = false
    }
  }, [key, load, onSessionExpired])

  if (loaded === null || loaded.key !== key) {
    return { data: null, error: null }
  }
  return { data: loaded.data, error: loaded.error }
}
