import { Link } from 'react-router'
import ActiveClass from './ActiveClass.jsx'
import * as api from './api.js'
import Cover from './Cover.jsx'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'
import { useLoad } from './useLoad.js'

export default function MyClasses({ t }) {
  const { data: classes, error, reload } = useLoad(api.getMyClasses)
  const active = classes?.filter((item) => item.status === 'ACTIVE') ?? []
  const past = classes?.filter((item) => item.status !== 'ACTIVE') ?? []

  return (
    <section className="my-classes" aria-labelledby="my-classes-title">
      <div className="container">
        <PageTitle id="my-classes-title">{t.classes.title}</PageTitle>
        {error && <LoadError t={t} code={error} onRetry={reload} />}
        {!error && !classes && <p role="status">{t.loading}</p>}
        {classes?.length === 0 && (
          <>
            <p>{t.classes.empty}</p>
            <Link to="/courses" className="button">{t.classes.seeCourses}</Link>
          </>
        )}
        {active.length > 0 && (
          <ul className="active-classes">
            {active.map((item) => <ActiveClass key={item.id} t={t} item={item} />)}
          </ul>
        )}
        {past.length > 0 && (
          <>
            <h2 className="past-title">{t.classes.past}</h2>
            <ul className="course-list with-art past-list">
              {past.map((item) => <PastClass key={item.id} t={t} item={item} />)}
            </ul>
          </>
        )}
      </div>
    </section>
  )
}

function PastClass({ t, item }) {
  const address = item.status === 'WITHDRAWN' ? `/courses/${item.courseId}` : `/classes/${item.cohortId}/assignments`
  return (
    <li>
      <Cover title={item.courseTitle} small />
      <div>
        <h3><Link to={address}><bdi>{item.courseTitle}</bdi></Link></h3>
        <p className="soft"><bdi>{item.cohortName}</bdi></p>
      </div>
      <p>{t.classes.status[item.status]}{item.finalGrade != null && <>, <bdi>{item.finalGrade}</bdi></>}</p>
      <p>{item.certificateCode && <>{t.classes.certificate} <Link to={`/certificates/${item.certificateCode}`} dir="ltr" className="code">{item.certificateCode}</Link></>}</p>
    </li>
  )
}
