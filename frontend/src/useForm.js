import { useState } from 'react'

export function useForm(emptyValues, validate, send) {
  const [values, setValues] = useState(emptyValues)
  const [fieldErrors, setFieldErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [sending, setSending] = useState(false)

  function change(name, value) {
    setValues({ ...values, [name]: value })
    setFieldErrors({ ...fieldErrors, [name]: undefined })
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (sending) return

    const errors = validate(values)
    setFieldErrors(errors)
    setFormError(null)
    const firstWrongField = Object.keys(errors).find((name) => errors[name])
    if (firstWrongField) return event.currentTarget.elements[firstWrongField].focus()

    setSending(true)
    try {
      await send(values)
    } catch (error) {
      setFormError(error.code ?? 'UNKNOWN')
      setSending(false)
    }
  }

  return { values, fieldErrors, formError, sending, change, handleSubmit }
}

export function checkEmail(email) {
  if (!email.trim()) return 'emailMissing'
  if (!/^\S+@\S+\.\S+$/.test(email.trim())) return 'emailInvalid'
}

export function checkName(name) {
  if (!name.trim()) return 'nameMissing'
  if (name.trim().length < 3) return 'nameShort'
  if (!/^\p{L}[\p{L}\p{M} .'’-]*$/u.test(name.trim())) return 'nameLetters'
}

// same rule as CreateUserRequest
export function checkNewPassword(password) {
  if (!password) return 'newPasswordMissing'
  if (!/^[ -~]*$/.test(password)) return 'passwordCharacters'
  if (!/^(?=.*[A-Za-z])(?=.*[0-9]).{8,72}$/.test(password)) return 'passwordWeak'
}

const PHONE = /^01[0125][0-9]{8}$/ // same rule as EgyptianMobileValidator

// Arabic digits and spaces are fine too
export function cleanPhone(phone) {
  return phone
    .replace(/[٠-٩]/g, (digit) => '٠١٢٣٤٥٦٧٨٩'.indexOf(digit))
    .replace(/[\s-]/g, '')
}

export function checkPhone(phone) {
  if (phone.trim() && !PHONE.test(cleanPhone(phone))) return 'phoneInvalid'
}

export function isWholeNumber(text, min, max) {
  const number = Number(text)
  return text.trim() !== '' && Number.isInteger(number) && number >= min && number <= max
}

export const fieldProps = (t, form, name) => ({
  id: name,
  value: form.values[name],
  error: t.errors[form.fieldErrors[name]],
  onChange: (value) => form.change(name, value),
})
