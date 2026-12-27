import { useEffect, useState } from 'react'

// load must not change on every render, use useCallback
export function useLoad(load) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let outdated = false
    load().then(
      (result) => {
        if (outdated) return
        setData(result)
        setError(null)
      },
      (problem) => {
        if (outdated) return
        setError(problem.code ?? 'UNKNOWN')
      },
    )
    return () => { outdated = true }
  }, [load, attempt])

  return { data, error, setData, reload: () => setAttempt(attempt + 1) }
}
