import Courses from './Courses.jsx'
import ManagedCourses from './ManagedCourses.jsx'

export default function CoursesPage({ t, user }) {
  return (
    <main>
      {user.role === 'ADMIN'
        ? <ManagedCourses t={t} user={user} />
        : <Courses t={t} />}
    </main>
  )
}
