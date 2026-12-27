import { Link } from 'react-router'
import Footer from './Footer.jsx'
import VisitorHeader from './VisitorHeader.jsx'

export default function VisitorPage({ t, topButtons, children }) {
  return (
    <>
      <VisitorHeader topButtons={topButtons}>
        <Link to="/login" className="link">{t.login.submit}</Link>
      </VisitorHeader>
      {children}
      <Footer t={t} />
    </>
  )
}
