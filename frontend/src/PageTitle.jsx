import { useEffect, useRef } from 'react'

export default function PageTitle({ children, ...rest }) {
  const heading = useRef(null)
  useEffect(() => {
    document.title = `${heading.current.textContent} · LMS Academy`
    return () => { document.title = 'LMS Academy' }
  })
  return <h1 ref={heading} {...rest}>{children}</h1>
}
