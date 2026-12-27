import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import ConfirmDialog from './ConfirmDialog.jsx'
import Cover from './Cover.jsx'
import { formatDate } from './dates.js'
import LessonList from './LessonList.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { findMyClass, useCourse } from './useCourse.js'

export default function CoursePage({ t, user }) {
  const { id } = useParams()
  const isStudent = user.role === 'STUDENT'
  const { data, error, reload, setMyClasses } = useCourse(id, user)

  useEffect(() => { window.scrollTo(0, 0) }, [id])

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} to="/courses" back={t.course.back} />

  const { course, cohorts, myClasses } = data
  const myClass = findMyClass(data)
  return (
    <main>
      <div className="course-top big">
        <div className="container with-picture">
          <div>
            <Link to="/courses" className="back">{t.course.back}</Link>
            <PageTitle><bdi>{course.title}</bdi></PageTitle>
            <p className="course-facts">
              <span>{t.courses.by} <bdi>{course.instructorName}</bdi></span>
              <span>{t.courses.levels[course.level]}</span>
            </p>
            {(user.role === 'ADMIN' || user.id === course.instructorId) && (
              <Link to={`/teach/courses/${course.id}`} className="panel-link">{t.teach.manage}</Link>
            )}
            {course.description && <p className="course-description"><bdi>{course.description}</bdi></p>}
          </div>
          <Cover title={course.title} />
        </div>
      </div>

      <div className={myClass ? 'container course-columns lessons-first' : 'container course-columns'}>
        <section aria-labelledby="classes-title">
          <h2 id="classes-title">{t.course.classes}</h2>
          {course.prerequisite && (
            <p className="prerequisite">
              {t.course.prerequisite}{' '}
              <Link to={`/courses/${course.prerequisite.id}`}><bdi>{course.prerequisite.title}</bdi></Link>
            </p>
          )}
          <Cohorts
            t={t}
            cohorts={cohorts}
            myClasses={myClasses}
            canJoin={isStudent}
            canManage={user.role === 'ADMIN'}
            onJoined={(enrollment) => setMyClasses([...myClasses, enrollment])}
            onLeft={(left) => setMyClasses(myClasses.map((item) => (item === left ? { ...item, status: 'WITHDRAWN' } : item)))}
          />
        </section>

        <section aria-labelledby="lessons-title">
          <h2 id="lessons-title">{t.course.lessons}</h2>
          <LessonList t={t} course={course} completedIds={myClass ? myClass.completedLessonIds ?? [] : null} />
        </section>
      </div>
    </main>
  )
}

function Cohorts({ t, cohorts, myClasses, canJoin, canManage, onJoined, onLeft }) {
  const [joiningId, setJoiningId] = useState(null)
  const [problem, setProblem] = useState(null)
  const [leaving, setLeaving] = useState(null)

  const visible = cohorts.filter((cohort) => cohort.status !== 'CANCELLED')
  if (visible.length === 0) return <p>{t.course.noClasses}</p>

  async function join(cohortId) {
    if (joiningId) return
    setJoiningId(cohortId)
    setProblem(null)
    try {
      onJoined(await api.joinCohort(cohortId))
    } catch (error) {
      setProblem({ cohortId, code: error.code })
    }
    setJoiningId(null)
  }

  async function leave() {
    await api.leaveClass(leaving.id)
    onLeft(leaving)
    setLeaving(null)
  }

  return (
    <>
      <ul className="cohort-list">
        {visible.map((cohort) => {
          const mine = myClasses.find((item) => item.cohortId === cohort.id)
          return (
            <li key={cohort.id}>
              <h3><bdi>{cohort.name}</bdi></h3>
              <dl>
                <div><dt>{t.course.starts}</dt><dd>{formatDate(cohort.startDate, t.locale)}</dd></div>
                <div><dt>{t.course.ends}</dt><dd>{formatDate(cohort.endDate, t.locale)}</dd></div>
                <div><dt>{t.course.size}</dt><dd>{cohort.capacity}</dd></div>
              </dl>
              <div className="cohort-action" role="status">
                {mine && <p className="joined">{t.course.mine[mine.status]}</p>}
                {mine && mine.status !== 'WITHDRAWN' && (
                  <Link to={`/classes/${cohort.id}/assignments`} className="panel-link">{t.assignments.title}</Link>
                )}
                {mine?.status === 'ACTIVE' && (
                  <button type="button" className="panel-link plain" onClick={() => setLeaving(mine)}>{t.course.leave.button}</button>
                )}
                {!mine && cohort.status !== 'OPEN' && <p>{t.course.closed[cohort.status]}</p>}
              </div>
              {canManage && <Link to={`/admin/classes/${cohort.id}`} className="panel-link">{t.admin.manage}</Link>}
              {!mine && canJoin && cohort.status === 'OPEN' && (
                <button
                  type="button"
                  className="button"
                  aria-disabled={joiningId === cohort.id}
                  onClick={() => join(cohort.id)}
                >
                  {joiningId === cohort.id ? t.course.joining : t.course.join}
                </button>
              )}
              {problem?.cohortId === cohort.id && (
                <p className="field-error" role="alert">{t.errors[problem.code] ?? t.errors.UNKNOWN}</p>
              )}
            </li>
          )
        })}
      </ul>
      {leaving && <ConfirmDialog t={t} text={t.course.leave} onConfirm={leave} onCancel={() => setLeaving(null)} />}
    </>
  )
}
