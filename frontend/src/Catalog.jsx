import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import LoadError from './LoadError.jsx'
import { useLoad } from './useLoad.js'

export default function Catalog({ t, max, heading: Heading = 'h2' }) {
  const { data, error, reload } = useLoad(api.getCatalog)
  if (error) return <LoadError t={t} code={error} onRetry={reload} />
  if (!data) return <p role="status">{t.loading}</p>
  if (data.length === 0) return <p>{t.catalog.empty}</p>
  return (
    <ul className="course-cards">
      {data.slice(0, max).map((course) => (
        <li key={course.id}>
          <Cover title={course.title} />
          <Heading><Link to={`/courses/${course.id}`}><bdi>{course.title}</bdi></Link></Heading>
          <p className="soft">{t.courses.levels[course.level]} · {t.catalog.lessons(course.lessonCount)}</p>
        </li>
      ))}
    </ul>
  )
}
