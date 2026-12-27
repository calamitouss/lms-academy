import { useCallback } from 'react'
import * as api from './api.js'
import LoadError from './LoadError.jsx'
import { useLoad } from './useLoad.js'

export default function BestResults({ t, cohortId, user }) {
  const load = useCallback(() => api.getLeaderboard(cohortId), [cohortId])
  const { data, error, reload } = useLoad(load)
  if (data?.length === 0) return null
  return (
    <section className="best" aria-labelledby="best-title">
      <h2 id="best-title">{t.classes.best}</h2>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      <ol>
        {data?.map((row) => (
          <li key={row.studentId} className={row.studentId === user.id ? 'me' : undefined}>
            <span className="soft">{row.rank}</span>
            <bdi>{row.studentName}</bdi>
            <bdi dir="ltr">{row.finalGrade}</bdi>
          </li>
        ))}
      </ol>
    </section>
  )
}
