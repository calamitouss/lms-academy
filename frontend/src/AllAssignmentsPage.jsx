import { Link } from 'react-router'
import * as api from './api.js'
import Cover from './Cover.jsx'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'
import StudentAssignments from './StudentAssignments.jsx'
import TeachAssignments from './TeachAssignments.jsx'
import { useLoad } from './useLoad.js'

async function loadForStudent() {
  const myClasses = (await api.getMyClasses()).filter((item) => item.status !== 'WITHDRAWN')
  return Promise.all(myClasses.map(async (myClass) => {
    const [assignments, submissions] = await Promise.all([
      api.getAssignments(myClass.cohortId),
      api.getMySubmissions(myClass.cohortId),
    ])
    return { myClass, assignments, submissions }
  }))
}

async function loadForInstructor() {
  const courses = (await api.getManagedCourses()).filter((course) => course.status !== 'ARCHIVED')
  const groups = await Promise.all(courses.map(async (course) => {
    const classes = (await api.getCohorts(course.id)).filter((item) => item.status !== 'CANCELLED')
    return {
      course,
      classes: await Promise.all(classes.map(async (item) => ({ item, assignments: await api.getAssignments(item.id) }))),
    }
  }))
  // courses without a class come last
  return groups.toSorted((a, b) => (b.classes.length > 0) - (a.classes.length > 0))
}

export default function AllAssignmentsPage({ t, user }) {
  const isStudent = user.role === 'STUDENT'
  const { data, error, reload } = useLoad(isStudent ? loadForStudent : loadForInstructor)

  return (
    <main className="container form-page">
      <PageTitle>{t.assignments.title}</PageTitle>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      {!error && !data && <p role="status">{t.loading}</p>}
      {!error && data?.length === 0 && (
        isStudent
          ? <p>{t.assignments.noClasses} <Link to="/courses">{t.classes.seeCourses}</Link></p>
          : <p>{t.teach.noCourses}</p>
      )}
      <div className="groups">
        {!error && isStudent && data?.map((group) => (
          <section key={group.myClass.id}>
            <GroupHead title={group.myClass.courseTitle}><bdi>{group.myClass.cohortName}</bdi></GroupHead>
            <StudentAssignments t={t} heading="h3" {...group} />
          </section>
        ))}
        {!error && !isStudent && data?.map(({ course, classes }) => (
          classes.length === 0 ? (
            <section key={course.id}>
              <GroupHead title={course.title}>
                {course.status === 'DRAFT' ? t.teach.draftNoAssignments : t.teach.classFirst}
              </GroupHead>
            </section>
          ) : classes.map(({ item, assignments }) => (
            <section key={`${course.id}-${item.id}`}>
              <GroupHead title={course.title}><bdi>{item.name}</bdi> · {t.admin.statuses[item.status]}</GroupHead>
              <TeachAssignments t={t} item={item} assignments={assignments} />
            </section>
          ))
        ))}
      </div>
    </main>
  )
}

function GroupHead({ title, children }) {
  return (
    <div className="group-head">
      <Cover title={title} small />
      <div>
        <h2><bdi>{title}</bdi></h2>
        <p className="soft">{children}</p>
      </div>
    </div>
  )
}
