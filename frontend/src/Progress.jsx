export default function Progress({ t, percent = 0 }) {
  return (
    <>
      <div className="progress" role="progressbar" aria-label={t.classes.progress} aria-valuenow={percent}>
        <span style={{ width: `${percent}%` }} />
      </div>
      <p className="fact"><span>{t.classes.progress}</span> <strong dir="ltr">{percent}%</strong></p>
    </>
  )
}
