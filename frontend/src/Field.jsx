import { useState } from 'react'

export default function Field({ id, label, hint, error, onChange, as: Box = 'input', button, children, ...boxProps }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <div className="field-box">
        <Box
          id={id}
          onChange={(event) => onChange(event.target.value)}
          aria-invalid={Boolean(error)}
          aria-describedby={`${id}-help`}
          {...boxProps}
        >
          {children}
        </Box>
        {button}
      </div>
      <p className={error ? 'field-error' : 'field-hint'} id={`${id}-help`}>{error ?? hint}</p>
    </div>
  )
}

export function PasswordField({ t, ...fieldProps }) {
  const [visible, setVisible] = useState(false)
  const eye = (
    <button
      type="button"
      className="eye"
      aria-label={visible ? t.form.hide : t.form.show}
      onClick={() => setVisible(!visible)}
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
        <circle cx="12" cy="12" r="3" />
        {visible && <path d="M4 4l16 16" />}
      </svg>
    </button>
  )
  return <Field {...fieldProps} type={visible ? 'text' : 'password'} dir="ltr" data-eye button={eye} />
}
