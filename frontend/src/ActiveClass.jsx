import { useCallback } from 'react'
import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import { coverClass } from './covers.js'
import { formatDateTime } from './dates.js'
import LessonList from './LessonList.jsx'
import LoadError from './LoadError.jsx'
import { getState } from './useAssignments.js'
import { useLoad } from './useLoad.js'

export default function ActiveClass({ t, item }) {
  const load = useCallback(async () => {
    const [course, assignments, submissions] = await Promise.all([
      api.getCourse(item.courseId),
      api.getAssignments(item.cohortId),
      api.getMySubmissions(item.cohortId),
    ])
    return { course, assignments, submissions }
  }, [item.courseId, item.cohortId])
  const { data, error, reload } = useLoad(load)

  return (
    <li className="active-class">
      <div className="class-head">
        <h2><Link to={`/courses/${item.courseId}`}><bdi>{item.courseTitle}</bdi></Link></h2>
        <p className="soft"><bdi>{item.cohortName}</bdi></p>
      </div>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      {!error && !data && <p role="status">{t.loading}</p>}
      {data && (
        <div className="class-body">
          <NextLesson t={t} item={item} course={data.course} />
          <div>
            <LessonList t={t} course={data.course} completedIds={item.completedLessonIds ?? []} />
            <ToSend t={t} item={item} {...data} />
          </div>
        </div>
      )}
    </li>
  )
}

function NextLesson({ t, item, course }) {
  const completedIds = item.completedLessonIds ?? []
  const index = course.lessons.findIndex(({ id }) => !completedIds.includes(id))
  const lesson = course.lessons[index]
  const total = course.lessons.length
  return (
    <div className={`next-lesson ${coverClass(course.title)}`}>
      <Cover title={course.title} />
      <p>{lesson ? t.classes.nextIs(index + 1, total) : t.classes.lessonsDone(completedIds.length, total)}</p>
      <p className="next-title">{lesson ? <bdi>{lesson.title}</bdi> : t.classes.allDone}</p>
      {lesson && (
        <Link to={`/courses/${course.id}/lessons/${lesson.id}`} className="button light">
          {completedIds.length > 0 ? t.classes.goOn : t.classes.begin}
        </Link>
      )}
    </div>
  )
}

function ToSend({ t, item, assignments, submissions }) {
  const address = `/classes/${item.cohortId}/assignments`
  const waiting = assignments.filter((assignment) => {
    const submission = submissions.find(({ assignmentId }) => assignmentId === assignment.id)
    return ['open', 'late'].includes(getState(assignment, submission, item))
  })
  return (
    <div className="to-send">
      <h3><Link to={address}>{t.assignments.title}</Link></h3>
      {waiting.length === 0 && <p className="soft">{t.classes.nothingToSend}</p>}
      <ul>
        {waiting.map((assignment) => (
          <li key={assignment.id}>
            <Link to={`${address}/${assignment.id}`}><bdi>{assignment.title}</bdi></Link>
            <span className="soft">{t.assignments.due} {formatDateTime(assignment.dueAt, t.locale)}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
