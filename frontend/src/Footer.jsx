import { Link } from 'react-router'

export default function Footer({ t }) {
  return (
    <footer className="footer container">
      <span dir="ltr">LMS Academy</span>
      <nav aria-label={t.menu}>
        <Link to="/courses">{t.courses.title}</Link>
        <Link to="/certificates">{t.certificate.check}</Link>
        <Link to="/signup">{t.login.signUp}</Link>
      </nav>
    </footer>
  )
}
