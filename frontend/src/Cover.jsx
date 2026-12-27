import { getCover } from './covers.js'

export default function Cover({ title, small }) {
  const { name, keyword, code } = getCover(title)
  return (
    <div className={`cover cover-${name}${small ? ' small' : ''}`} dir="ltr" aria-hidden="true">
      {!small && code ? (
        <pre>{code.split('\n').map((line, index) => <code key={line} style={{ '--line-number': index }}>{line}</code>)}</pre>
      ) : <span>{keyword}</span>}
    </div>
  )
}
