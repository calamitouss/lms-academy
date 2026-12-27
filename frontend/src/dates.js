// the backend sends UTC without the Z
export const utcDate = (text) => new Date(`${text}Z`)

export const formatDateTime = (text, locale) =>
  utcDate(text).toLocaleString(locale, { day: 'numeric', month: 'long', year: 'numeric', hour: 'numeric', minute: '2-digit' })

export const formatDate = (text, locale) =>
  new Date(`${text}T00:00`).toLocaleDateString(locale, { day: 'numeric', month: 'long', year: 'numeric' })

export const formatShortDay = (text, locale) =>
  new Date(`${text}T00:00`).toLocaleDateString(locale, { day: 'numeric', month: locale.startsWith('ar') ? 'long' : 'short' })

export function toInput(text) {
  const date = utcDate(text)
  return new Date(date - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export const toUtc = (localTime) => new Date(localTime).toISOString().slice(0, 19)
