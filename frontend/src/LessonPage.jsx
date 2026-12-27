import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import AskAi from './AskAi.jsx'
import LessonList from './LessonList.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import Progress from './Progress.jsx'
import RichText from './RichText.jsx'
import { findMyClass, useCourse } from './useCourse.js'

export default function LessonPage({ t, user }) {
  const { id, lessonId } = useParams()
  const { data, error, reload, setMyClasses } = useCourse(id, user)

  useEffect(() => { window.scrollTo(0, 0) }, [lessonId])

  const index = data ? data.course.lessons.findIndex((item) => String(item.id) === lessonId) : -1
  const problem = error ?? (data && index === -1 ? 'LESSON_NOT_FOUND' : null)
  if (problem || !data) {
    return (
      <PageMessage
        t={t}
        error={problem}
        onRetry={reload}
        to={error ? '/courses' : `/courses/${id}`}
        back={error ? t.course.back : data?.course.title}
      />
    )
  }

  const { course, cohorts, myClasses } = data
  const lesson = course.lessons[index]
  const nextLesson = course.lessons[index + 1]
  const myClass = findMyClass(data)
  const completedIds = myClass ? myClass.completedLessonIds ?? [] : null
  const done = Boolean(completedIds?.includes(lesson.id))

  function handleDone({ progressPercent }) {
    const updated = { ...myClass, progressPercent, completedLessonIds: [...completedIds, lesson.id] }
    setMyClasses(myClasses.map((item) => (item.id === myClass.id ? updated : item)))
  }

  return (
    <main>
      <PageTop course={course.title} to={`/courses/${course.id}`} back={course.title} title={lesson.title}>
        <p className="course-facts">
          <span>{t.lesson.position(index + 1, course.lessons.length)}</span>
          {lesson.durationMinutes && <span>{lesson.durationMinutes} {t.course.minutes}</span>}
        </p>
      </PageTop>

      <div className="container course-columns lesson-columns">
        <article>
          <RichText t={t} text={lesson.content || t.lesson.empty} />
          {user.role === 'STUDENT' && (
            <LessonActions
              key={lesson.id}
              t={t}
              courseId={course.id}
              lessonId={lesson.id}
              myClass={myClass}
              classStatus={cohorts.find((cohort) => cohort.id === myClass?.cohortId)?.status}
              done={done}
              onDone={handleDone}
            />
          )}
          {nextLesson && (
            <Link to={`/courses/${course.id}/lessons/${nextLesson.id}`} className={done ? 'button' : 'after'}>
              {t.preview.next}: <bdi>{nextLesson.title}</bdi>
            </Link>
          )}
          {myClass?.status === 'ACTIVE' && <AskAi key={`ask-${lesson.id}`} t={t} lessonId={lesson.id} />}
        </article>

        <section aria-labelledby="lessons-title">
          <h2 id="lessons-title">{t.course.lessons}</h2>
          {myClass && <Progress t={t} percent={myClass.progressPercent} />}
          <LessonList t={t} course={course} completedIds={completedIds} currentId={lesson.id} />
        </section>
      </div>
    </main>
  )
}

function LessonActions({ t, courseId, lessonId, myClass, classStatus, done, onDone }) {
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

  async function markDone() {
    if (sending) return
    setSending(true)
    setError(null)
    try {
      onDone(await api.completeLesson(myClass.id, lessonId))
    } catch (problem) {
      setError(problem.code)
    }
    setSending(false)
  }

  const canMark = myClass?.status === 'ACTIVE' && classStatus === 'IN_PROGRESS'
  return (
    <div className="lesson-actions">
      <div role="status">
        {done && <p className="joined">{t.lesson.done}</p>}
        {!done && !myClass && (
          <p>{t.lesson.notInClass} <Link to={`/courses/${courseId}`}>{t.lesson.seeClasses}</Link></p>
        )}
        {!done && myClass?.status === 'ACTIVE' && classStatus === 'OPEN' && <p>{t.lesson.notStarted}</p>}
        {!done && myClass && !canMark && classStatus !== 'OPEN' && <p>{t.lesson.classOver}</p>}
      </div>
      {!done && canMark && (
        <button type="button" className="button" aria-disabled={sending} onClick={markDone}>
          {sending ? t.lesson.saving : t.lesson.markDone}
        </button>
      )}
      {error && <p className="field-error" role="alert">{t.errors[error] ?? t.errors.UNKNOWN}</p>}
    </div>
  )
}
