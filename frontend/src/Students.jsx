import { useEffect, useState } from 'react'
import * as api from './api.js'
import LoadError from './LoadError.jsx'

export default function Students({ t, cohortId }) {
  const [students, setStudents] = useState(null)
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [error, setError] = useState(null)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let outdated = false
    api.getStudents(cohortId, page).then(
      (result) => {
        if (outdated) return
        setStudents((before) => (page === 0 ? result.items : [...before, ...result.items]))
        setHasMore(page + 1 < result.totalPages)
        setError(null)
      },
      (problem) => {
        if (outdated) return
        setError(problem.code)
      },
    )
    return () => { outdated = true }
  }, [cohortId, page, attempt])

  const text = t.admin
  return (
    <section aria-labelledby="students-title">
      <h2 id="students-title">{text.studentsTitle}</h2>
      {students?.length === 0 && <p>{text.noStudents}</p>}
      {students?.length > 0 && (
        <table className="students">
          <thead>
            <tr>
              <th scope="col">{text.name}</th>
              <th scope="col">{t.form.email}</th>
              <th scope="col">{text.status}</th>
              <th scope="col">{t.classes.grade}</th>
            </tr>
          </thead>
          <tbody>
            {students.map((student) => (
              <tr key={student.enrollmentId}>
                <th scope="row"><bdi>{student.studentName}</bdi></th>
                <td className="soft"><bdi dir="ltr">{student.email}</bdi></td>
                <td>{text.studentStatuses[student.status]}</td>
                <td>{student.finalGrade ?? '–'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {error && <LoadError t={t} code={error} onRetry={() => setAttempt(attempt + 1)} />}
      {!error && !students && <p role="status">{t.loading}</p>}
      {!error && hasMore && (
        <button type="button" className="button quiet" onClick={() => setPage(page + 1)}>{t.courses.more}</button>
      )}
    </section>
  )
}
