import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import ConfirmDialog from './ConfirmDialog.jsx'
import { formatDate } from './dates.js'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import Students from './Students.jsx'
import { useLoad } from './useLoad.js'

// same rules as CohortStatus
const ACTIONS = { OPEN: ['start', 'cancel'], IN_PROGRESS: ['close', 'cancel'], COMPLETED: [], CANCELLED: [] }

const RUN = {
  start: (id) => api.changeClassStatus(id, 'IN_PROGRESS'),
  cancel: (id) => api.changeClassStatus(id, 'CANCELLED'),
  close: (id) => api.closeClass(id),
}

export default function AdminClassPage({ t }) {
  const { cohortId } = useParams()
  const load = useCallback(async () => {
    const classes = await api.getAllClasses()
    return { item: classes.find((one) => String(one.id) === cohortId) }
  }, [cohortId])
  const { data, error, reload } = useLoad(load)
  const [asking, setAsking] = useState(null)
  const text = t.admin

  const problem = error ?? (data && !data.item ? 'CLASS_NOT_FOUND' : null)
  if (problem || !data) return <PageMessage t={t} error={problem} onRetry={reload} back={text.classes} />

  const { item } = data

  async function run() {
    await RUN[asking](item.id)
    setAsking(null)
    reload()
  }

  return (
    <main>
      <PageTop course={item.courseTitle} to="/" back={text.classes} title={item.name}>
        <p className="course-facts">
          <Link to={`/courses/${item.courseId}`}><bdi>{item.courseTitle}</bdi></Link>
          <span>{formatDate(item.startDate, t.locale)} – {formatDate(item.endDate, t.locale)}</span>
          <span>{text.students(item.enrolledCount ?? 0, item.capacity)}</span>
        </p>
      </PageTop>

      <div className="container admin-class">
        <section aria-labelledby="status-title">
          <h2 id="status-title" className="visually-hidden">{text.status}</h2>
          <div role="status">
            <p className={`big-status class-${item.status}`}>{text.statuses[item.status]}</p>
            <p>
              {item.status === 'COMPLETED'
                ? text.result(item.passedCount ?? 0, item.enrolledCount ?? 0, item.averageFinalGrade)
                : text.explain[item.status]}
            </p>
          </div>
          {ACTIONS[item.status].length > 0 && (
            <div className="actions">
              {ACTIONS[item.status].map((action) => (
                <button
                  key={action}
                  type="button"
                  className={action === 'cancel' ? 'button quiet' : 'button'}
                  onClick={() => setAsking(action)}
                >
                  {text.actions[action].button}
                </button>
              ))}
            </div>
          )}
        </section>

        {/* loads the grades again after the class is closed */}
        <Students key={item.status} t={t} cohortId={item.id} />
      </div>

      {asking && (
        <ConfirmDialog t={t} text={text.actions[asking]} onConfirm={run} onCancel={() => setAsking(null)} />
      )}
    </main>
  )
}
