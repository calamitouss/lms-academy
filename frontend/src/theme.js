import { flushSync } from 'react-dom'

export function openFrom(button, change) {
  if (!document.startViewTransition) return change()

  const { left, top, width, height } = button.getBoundingClientRect()
  const root = document.documentElement
  root.style.setProperty('--from-x', `${left + width / 2}px`)
  root.style.setProperty('--from-y', `${top + height / 2}px`)
  // the browser needs the finished page for its "after" picture
  document.startViewTransition(() => flushSync(change))
}
