import { Link } from 'react-router'
import Menu from './Menu.jsx'

export default function Header({ t, user, topButtons, onLogout }) {
  return (
    <div className="top">
      <header className="header container">
        <Link to="/" className="brand" dir="ltr">LMS Academy</Link>
        <Menu t={t} role={user.role} />
        <div className="header-end">
          {topButtons}
          <button type="button" className="link" onClick={onLogout}>{t.logout}</button>
        </div>
      </header>
    </div>
  )
}
