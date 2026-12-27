import { useEffect, useRef, useState } from 'react'

const CHANGED = {
  INVALID_STATUS_TRANSITION: 'CLASS_CHANGED',
  COHORT_NOT_IN_PROGRESS: 'CLASS_CHANGED',
  INVALID_COURSE_STATE: 'COURSE_CHANGED',
}

export default function ConfirmDialog({ t, text, onConfirm, onCancel }) {
  const dialog = useRef(null)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    const element = dialog.current
    element.showModal()
    return () => element.close()
  }, [])

  async function confirm() {
    if (sending) return
    setSending(true)
    setError(null)
    try {
      await onConfirm()
    } catch (problem) {
      setError(CHANGED[problem.code] ?? problem.code)
      setSending(false)
    }
  }

  return (
    <dialog
      ref={dialog}
      className="confirm"
      aria-labelledby="confirm-title"
      aria-describedby="confirm-text"
      onCancel={(event) => {
        event.preventDefault() // React closes it
        if (!sending) onCancel()
      }}
    >
      <h2 id="confirm-title">{text.title}</h2>
      <p id="confirm-text">{text.warning}</p>
      <div className="form-error" role="alert">
        {error && <p>{t.errors[error] ?? t.errors.UNKNOWN}</p>}
      </div>
      <div className="actions">
        <button type="button" className="button quiet" aria-disabled={sending} onClick={() => !sending && onCancel()}>
          {t.admin.goBack}
        </button>
        <button type="button" className="button" aria-disabled={sending} onClick={confirm}>
          {sending ? t.admin.working : text.button}
        </button>
      </div>
    </dialog>
  )
}
