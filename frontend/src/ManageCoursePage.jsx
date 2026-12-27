import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import ConfirmDialog from './ConfirmDialog.jsx'
import { formatDate } from './dates.js'
import LessonList from './LessonList.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import { coursesAddress, loadCourse } from './teaching.js'
import { useLoad } from './useLoad.js'

const RUN = { publish: api.publishCourse, archive: api.archiveCourse }

export default function ManageCoursePage({ t, user }) {
  const { id } = useParams()
  const load = useCallback(() => loadCourse(id, user), [id, user])
  const { data, error, reload } = useLoad(load)
  const [asking, setAsking] = useState(null)
  const text = t.teach

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />

  const { course, classes } = data
  const archived = course.status === 'ARCHIVED'
  const hasLessons = course.lessons.length > 0
  let action = null
  if (course.status === 'DRAFT' && hasLessons) action = 'publish'
  if (course.status === 'PUBLISHED') action = 'archive'

  async function run() {
    await RUN[asking](course.id)
    setAsking(null)
    reload()
  }

  return (
    <main>
      <PageTop course={course.title} to={coursesAddress(user)} back={user.role === 'ADMIN' ? t.courses.title : text.myCourses} title={course.title}>
        <p className="course-facts">
          <span>{t.courses.by} <bdi>{course.instructorName}</bdi></span>
          <span>{t.courses.levels[course.level]}</span>
        </p>
        <p className="course-description long-text"><bdi>{course.description}</bdi></p>
      </PageTop>

      <div className="container admin-class">
        <section aria-labelledby="status-title">
          <h2 id="status-title" className="visually-hidden">{t.admin.status}</h2>
          <div role="status">
            <p className={`big-status course-${course.status}`}>{text.statuses[course.status]}</p>
            <p>{course.status === 'DRAFT' && !hasLessons ? text.needsLesson : text.explain[course.status]}</p>
          </div>
          {!archived && (
            <div className="actions">
              {action === 'publish' && (
                <button type="button" className="button" onClick={() => setAsking('publish')}>{text.actions.publish.button}</button>
              )}
              <Link to={`/teach/courses/${course.id}/edit`} className="button quiet">{text.editCourse}</Link>
              {action === 'archive' && (
                <button type="button" className="button quiet" onClick={() => setAsking('archive')}>{text.actions.archive.button}</button>
              )}
            </div>
          )}
        </section>

        <section aria-labelledby="lessons-title">
          <h2 id="lessons-title">{t.course.lessons}</h2>
          {!hasLessons && <p>{text.noLessons}</p>}
          {hasLessons && !archived && <p className="soft">{text.lessonsHint}</p>}
          {hasLessons && (
            <div className="lessons-box">
              <LessonList
                t={t}
                course={course}
                completedIds={null}
                linkTo={archived ? undefined : (lesson) => `/teach/courses/${course.id}/lessons/${lesson.id}/edit`}
              />
            </div>
          )}
          {!archived && (
            <div className="actions">
              <Link to={`/teach/courses/${course.id}/lessons/new`} className={hasLessons ? 'button quiet' : 'button'}>
                {text.addLesson}
              </Link>
            </div>
          )}
        </section>

        <section aria-labelledby="classes-title">
          <h2 id="classes-title">{t.course.classes}</h2>
          {classes.length === 0 && <p>{user.role === 'ADMIN' ? t.admin.noClasses : text.noClasses}</p>}
          {classes.length > 0 && (
            <ul className="course-list">
              {classes.map((item) => (
                <li key={item.id}>
                  <h3>
                    <Link to={user.role === 'ADMIN' ? `/admin/classes/${item.id}` : `/teach/courses/${course.id}/classes/${item.id}`}>
                      <bdi>{item.name}</bdi>
                    </Link>
                  </h3>
                  <p className="soft">{t.admin.starts} {formatDate(item.startDate, t.locale)}</p>
                  <p className={`level class-${item.status}`}>{t.admin.statuses[item.status]}</p>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      {asking && (
        <ConfirmDialog t={t} text={text.actions[asking]} onConfirm={run} onCancel={() => setAsking(null)} />
      )}
    </main>
  )
}
