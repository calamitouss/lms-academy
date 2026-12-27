import { Link } from 'react-router'
import PageTitle from './PageTitle.jsx'

export default function NotFoundPage({ t }) {
  return (
    <main className="container form-page">
      <PageTitle>{t.notFound.title}</PageTitle>
      <p>{t.notFound.text}</p>
      <Link to="/" className="button after-text">{t.teach.home}</Link>
    </main>
  )
}
