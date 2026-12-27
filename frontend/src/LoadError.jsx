export default function LoadError({ t, code, onRetry }) {
  return (
    <div className="load-error" role="alert">
      <p>{t.errors[code] ?? t.errors.UNKNOWN}</p>
      {onRetry && <button type="button" className="link" onClick={onRetry}>{t.retry}</button>}
    </div>
  )
}
