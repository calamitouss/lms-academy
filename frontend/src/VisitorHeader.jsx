import { Link } from 'react-router'

export default function VisitorHeader({ topButtons, children }) {
  return (
    <div className="top">
      <header className="header container">
        <Link to="/" className="brand" dir="ltr">LMS Academy</Link>
        <div className="header-end">
          {topButtons}
          {children}
        </div>
      </header>
    </div>
  )
}
