import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import { formatDate } from './dates.js'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'
import { useLoad } from './useLoad.js'

const ORDER = ['IN_PROGRESS', 'OPEN', 'COMPLETED', 'CANCELLED']

export default function AdminClasses({ t }) {
  const { data: classes, error, reload } = useLoad(api.getAllClasses)
  const text = t.admin
  const sorted = classes?.toSorted((a, b) => ORDER.indexOf(a.status) - ORDER.indexOf(b.status))

  return (
    <section className="courses container" aria-labelledby="admin-classes-title">
      <div className="courses-head">
        <PageTitle id="admin-classes-title">{text.classes}</PageTitle>
        <div className="actions">
          <Link to="/admin/instructors/new" className="button quiet">{text.newInstructor}</Link>
          <Link to="/admin/classes/new" className="button">{text.newClass}</Link>
        </div>
      </div>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      {!error && !classes && <p role="status">{t.loading}</p>}
      {!error && classes?.length === 0 && <p>{text.noClasses}</p>}
      {!error && classes?.length > 0 && (
        <ul className="course-list with-art class-rows">
          {sorted.map((item) => (
            <li key={item.id}>
              <Cover title={item.courseTitle} small />
              <div>
                <h2><Link to={`/admin/classes/${item.id}`}><bdi>{item.name}</bdi></Link></h2>
                <p className="soft"><bdi>{item.courseTitle}</bdi></p>
              </div>
              <p className="soft">{text.starts} {formatDate(item.startDate, t.locale)}</p>
              <p>{text.students(item.enrolledCount ?? 0, item.capacity)}</p>
              <p className={`level class-${item.status}`}>{text.statuses[item.status]}</p>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
