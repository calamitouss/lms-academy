import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'
import { useLoad } from './useLoad.js'

export default function ManagedCourses({ t, user }) {
  const { data: courses, error, reload } = useLoad(api.getManagedCourses)
  const isAdmin = user.role === 'ADMIN'
  const text = t.teach

  return (
    <section className="courses container" aria-labelledby="managed-title">
      <div className="courses-head">
        <PageTitle id="managed-title">{isAdmin ? t.courses.title : text.myCourses}</PageTitle>
        <Link to="/teach/courses/new" className="button">{text.newCourse}</Link>
      </div>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      {!error && !courses && <p role="status">{t.loading}</p>}
      {!error && courses?.length === 0 && <p>{text.noCourses}</p>}
      {!error && courses?.length > 0 && (
        <ul className="course-list with-art">
          {courses.map((course) => (
            <li key={course.id}>
              <Cover title={course.title} small />
              <h2><Link to={`/teach/courses/${course.id}`}><bdi>{course.title}</bdi></Link></h2>
              <p className="soft">
                {isAdmin ? <>{t.courses.by} <bdi>{course.instructorName}</bdi></> : t.courses.levels[course.level]}
              </p>
              <p className={`level course-${course.status}`}>{text.statuses[course.status]}</p>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
