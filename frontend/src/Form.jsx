export default function Form({ t, form, submitText, sendingText, children }) {
  return (
    <form onSubmit={form.handleSubmit} noValidate>
      <div className="form-error" role="alert">
        {form.formError && <p>{t.errors[form.formError] ?? t.errors.UNKNOWN}</p>}
      </div>
      {children}
      <button type="submit" className="button" aria-disabled={form.sending}>
        {form.sending ? sendingText : submitText}
      </button>
    </form>
  )
}
