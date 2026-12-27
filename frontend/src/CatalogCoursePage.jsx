import { useCallback, useEffect } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import { formatDate } from './dates.js'
import LessonNode from './LessonNode.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { useLoad } from './useLoad.js'

export default function CatalogCoursePage({ t }) {
  const { id } = useParams()
  const load = useCallback(() => api.getCatalogCourse(id), [id])
  const { data: course, error, reload } = useLoad(load)

  useEffect(() => { window.scrollTo(0, 0) }, [id])

  if (error || !course) return <PageMessage t={t} error={error} onRetry={reload} to="/courses" back={t.course.back} />

  const minutes = course.lessons.reduce((sum, lesson) => sum + lesson.durationMinutes, 0)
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
              <span>{t.catalog.hours(Math.round(minutes / 30) / 2)}</span>
            </p>
            <p className="course-description"><bdi>{course.description}</bdi></p>
            <Link to="/signup" state={{ from: `/courses/${course.id}` }} className="button">{t.catalog.start}</Link>
          </div>
          <Cover title={course.title} />
        </div>
      </div>

      <div className="container course-columns">
        <section aria-labelledby="lessons-title">
          <h2 id="lessons-title">{t.course.lessons}</h2>
          <ol className="lesson-list">
            {course.lessons.map((lesson, index) => (
              <li key={lesson.id}>
                <LessonNode number={index + 1} />
                <bdi>{lesson.title}</bdi>
                <span className="soft">{lesson.durationMinutes} {t.course.minutes}</span>
              </li>
            ))}
          </ol>
        </section>

        <section aria-labelledby="classes-title">
          <h2 id="classes-title">{t.catalog.nextClasses}</h2>
          {course.prerequisiteTitle && (
            <p className="prerequisite">{t.course.prerequisite} <strong><bdi>{course.prerequisiteTitle}</bdi></strong></p>
          )}
          {course.openClasses.length === 0 && <p>{t.course.noClasses}</p>}
          {course.openClasses.length > 0 && (
            <ul className="cohort-list">
              {course.openClasses.map((item) => (
                <li key={item.id}>
                  <h3><bdi>{item.name}</bdi></h3>
                  <dl>
                    <div><dt>{t.course.starts}</dt><dd>{formatDate(item.startDate, t.locale)}</dd></div>
                    <div><dt>{t.course.ends}</dt><dd>{formatDate(item.endDate, t.locale)}</dd></div>
                    <div><dt>{t.course.size}</dt><dd>{item.capacity}</dd></div>
                  </dl>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </main>
  )
}
