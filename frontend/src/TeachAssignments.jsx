import { Link } from 'react-router'
import { formatDateTime } from './dates.js'

export default function TeachAssignments({ t, item, assignments }) {
  const address = `/teach/courses/${item.courseId}/classes/${item.id}/assignments`
  const canAdd = item.status === 'OPEN' || item.status === 'IN_PROGRESS'
  return (
    <>
      {assignments.length === 0 && <p>{t.teach.noAssignments}</p>}
      {assignments.length > 0 && (
        <ul className="course-list">
          {assignments.map((assignment) => (
            <li key={assignment.id}>
              <h3><Link to={`${address}/${assignment.id}`}><bdi>{assignment.title}</bdi></Link></h3>
              <p className="soft">{t.assignments.due} {formatDateTime(assignment.dueAt, t.locale)}</p>
              <p className="level">{t.assignments.worth(assignment.maxScore)}</p>
            </li>
          ))}
        </ul>
      )}
      {canAdd && (
        <div className="actions">
          <Link to={`${address}/new`} className="button">{t.teach.newAssignment}</Link>
        </div>
      )}
    </>
  )
}
