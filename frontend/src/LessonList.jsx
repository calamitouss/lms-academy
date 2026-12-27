import { Link } from 'react-router'
import LessonNode from './LessonNode.jsx'

export default function LessonList({ t, course, completedIds, currentId, linkTo }) {
  const address = linkTo ?? ((lesson) => `/courses/${course.id}/lessons/${lesson.id}`)
  const nextId = completedIds && course.lessons.find((lesson) => !completedIds.includes(lesson.id))?.id
  return (
    <ol className="lesson-list">
      {course.lessons.map((lesson, index) => {
        const done = completedIds?.includes(lesson.id)
        return (
          <li key={lesson.id}>
            <LessonNode number={index + 1} done={done} next={lesson.id === nextId} />
            <Link to={address(lesson)} aria-current={lesson.id === currentId ? 'page' : undefined}>
              <bdi>{lesson.title}</bdi>
              {done && <span className="visually-hidden"> ({t.preview.done})</span>}
            </Link>
            {lesson.durationMinutes && (
              <span className="soft">{lesson.durationMinutes} {t.course.minutes}</span>
            )}
          </li>
        )
      })}
    </ol>
  )
}
