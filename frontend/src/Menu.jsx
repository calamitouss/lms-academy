import { NavLink } from 'react-router'

function getLinks(t, role) {
  const courses = ['/courses', t.courses.title]
  const assignments = ['/assignments', t.assignments.title]
  const profile = ['/profile', t.profile.menu]
  if (role === 'ADMIN') return [['/', t.admin.classes], courses, profile]
  if (role === 'INSTRUCTOR') return [['/', t.teach.myCourses], ['/courses', t.teach.allCourses], assignments, profile]
  return [['/', t.classes.title], courses, assignments, profile]
}

export default function Menu({ t, role }) {
  return (
    <nav className="menu" aria-label={t.menu}>
      {getLinks(t, role).map(([to, name]) => <NavLink key={to} to={to} end={to === '/'}>{name}</NavLink>)}
    </nav>
  )
}
