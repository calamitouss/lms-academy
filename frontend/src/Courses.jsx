import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'

const LEVELS = ['', 'BEGINNER', 'INTERMEDIATE', 'ADVANCED']

export default function Courses({ t }) {
  const [search, setSearch] = useState('')
  const [level, setLevel] = useState('')
  const [page, setPage] = useState(0)
  const [attempt, setAttempt] = useState(0)
  const [courses, setCourses] = useState(null)
  const [hasMore, setHasMore] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    let outdated = false

    async function load() {
      try {
        const result = await api.getCourses({ search: search.trim(), level, page })
        if (outdated) return // a newer search has started
        setCourses((before) => (page === 0 ? result.items : [...before, ...result.items]))
        setHasMore(page + 1 < result.totalPages)
        setError(null)
      } catch (problem) {
        if (outdated) return
        setError(problem.code)
      }
    }

    // not for every letter
    const timer = setTimeout(load, search ? 300 : 0)
    return () => {
      outdated = true
      clearTimeout(timer)
    }
  }, [search, level, page, attempt])

  return (
    <section className="courses container" aria-labelledby="courses-title">
      <div className="courses-head">
        <PageTitle id="courses-title">{t.courses.title}</PageTitle>
        <div className="filters" role="search">
          <div className="field">
            <label htmlFor="search" className="visually-hidden">{t.courses.search}</label>
            <input
              id="search"
              type="search"
              placeholder={t.courses.search}
              value={search}
              onChange={(event) => { setSearch(event.target.value); setPage(0) }}
            />
          </div>
          <div className="pills" role="group" aria-label={t.courses.level}>
            {LEVELS.map((name) => (
              <button
                key={name}
                type="button"
                className="pill"
                aria-pressed={level === name}
                onClick={() => { setLevel(name); setPage(0) }}
              >
                {name ? t.courses.levels[name] : t.courses.allLevels}
              </button>
            ))}
          </div>
        </div>
      </div>

      {error && <LoadError t={t} code={error} onRetry={() => setAttempt(attempt + 1)} />}
      {!error && !courses && <p role="status">{t.loading}</p>}
      {!error && courses?.length === 0 && <p role="status">{t.courses.empty}</p>}
      {!error && courses?.length > 0 && (
        <ul className="course-cards">
          {courses.map((course) => (
            <li key={course.id}>
              <Cover title={course.title} />
              <h2><Link to={`/courses/${course.id}`}><bdi>{course.title}</bdi></Link></h2>
              <p className="soft">{t.courses.levels[course.level]} · <bdi>{course.instructorName}</bdi></p>
            </li>
          ))}
        </ul>
      )}
      {!error && hasMore && (
        <button type="button" className="button" onClick={() => setPage(page + 1)}>{t.courses.more}</button>
      )}
    </section>
  )
}
