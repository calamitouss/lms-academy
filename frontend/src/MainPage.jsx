import AdminClasses from './AdminClasses.jsx'
import ManagedCourses from './ManagedCourses.jsx'
import MyClasses from './MyClasses.jsx'

export default function MainPage({ t, user }) {
  return (
    <main>
      {user.role === 'STUDENT' && <MyClasses t={t} />}
      {user.role === 'INSTRUCTOR' && <ManagedCourses t={t} user={user} />}
      {user.role === 'ADMIN' && <AdminClasses t={t} />}
    </main>
  )
}
