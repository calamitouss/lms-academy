import { useParams } from 'react-router'
import BestResults from './BestResults.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import StudentAssignments from './StudentAssignments.jsx'
import { useAssignments } from './useAssignments.js'

export default function AssignmentsPage({ t, user }) {
  const { cohortId } = useParams()
  const { data, error, reload } = useAssignments(cohortId)

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} back={t.classes.title} />

  const { myClass } = data
  return (
    <main>
      <PageTop course={myClass.courseTitle} to={`/courses/${myClass.courseId}`} back={myClass.courseTitle} title={t.assignments.title}>
        <p className="course-facts"><bdi>{myClass.cohortName}</bdi></p>
      </PageTop>
      <div className="container assignments">
        <StudentAssignments t={t} {...data} />
        {myClass.finalGrade != null && <BestResults t={t} cohortId={cohortId} user={user} />}
      </div>
    </main>
  )
}
