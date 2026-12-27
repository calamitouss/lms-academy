import { useCallback } from 'react'
import { useParams } from 'react-router'
import { formatDate } from './dates.js'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import Students from './Students.jsx'
import TeachAssignments from './TeachAssignments.jsx'
import { loadClass } from './teaching.js'
import { useLoad } from './useLoad.js'

export default function TeachClassPage({ t, user }) {
  const { id, cohortId } = useParams()
  const load = useCallback(() => loadClass(id, cohortId, user), [id, cohortId, user])
  const { data, error, reload } = useLoad(load)

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />

  const { course, item, assignments } = data
  return (
    <main>
      <PageTop course={course.title} to={`/teach/courses/${id}`} back={course.title} title={item.name}>
        <p className="course-facts">
          <span>{t.admin.statuses[item.status]}</span>
          <span>{formatDate(item.startDate, t.locale)} – {formatDate(item.endDate, t.locale)}</span>
        </p>
      </PageTop>

      <div className="container admin-class">
        <section aria-labelledby="assignments-title">
          <h2 id="assignments-title">{t.assignments.title}</h2>
          <TeachAssignments t={t} item={item} assignments={assignments} />
        </section>

        <Students t={t} cohortId={item.id} />
      </div>
    </main>
  )
}
