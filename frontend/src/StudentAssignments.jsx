import { Link } from 'react-router'
import { formatDateTime } from './dates.js'
import { getState } from './useAssignments.js'

export default function StudentAssignments({ t, myClass, assignments, submissions, heading: Heading = 'h2' }) {
  if (assignments.length === 0) return <p>{t.assignments.empty}</p>
  return (
    <ul className="course-list">
      {assignments.map((assignment) => {
        const submission = submissions.find((item) => item.assignmentId === assignment.id)
        const state = getState(assignment, submission, myClass)
        return (
          <li key={assignment.id}>
            <Heading>
              <Link to={`/classes/${myClass.cohortId}/assignments/${assignment.id}`}><bdi>{assignment.title}</bdi></Link>
            </Heading>
            <p className="soft">{t.assignments.due} {formatDateTime(assignment.dueAt, t.locale)}</p>
            <p className={`level state-${state}`}>
              {state === 'graded'
                ? <bdi dir="ltr">{submission.finalScore} / {assignment.maxScore}</bdi>
                : t.assignments.states[state]}
            </p>
          </li>
        )
      })}
    </ul>
  )
}
