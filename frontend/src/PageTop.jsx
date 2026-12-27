import { Link } from 'react-router'
import Cover from './Cover.jsx'
import PageTitle from './PageTitle.jsx'

export default function PageTop({ course, to, back, title, children }) {
  return (
    <div className="course-top">
      <div className="container with-small-cover">
        <Cover title={course} small />
        <Link to={to} className="back"><bdi>{back}</bdi></Link>
        <PageTitle><bdi>{title}</bdi></PageTitle>
        {children}
      </div>
    </div>
  )
}
