import { Link } from 'react-router'
import LoadError from './LoadError.jsx'

export default function PageMessage({ t, error, onRetry, to = '/', back = t.teach.home }) {
  const canRetry = !/NOT_FOUND|NOT_MY/.test(error)
  return (
    <main className="container page-message">
      {!error && <p role="status">{t.loading}</p>}
      {error && (
        <>
          <Link to={to} className="back"><bdi>{back}</bdi></Link>
          <LoadError t={t} code={error} onRetry={canRetry ? onRetry : null} />
        </>
      )}
    </main>
  )
}
