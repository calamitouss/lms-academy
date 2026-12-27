export default function LessonNode({ number, done, next }) {
  return (
    <span className={`node${done ? ' done' : ''}${next ? ' next-node' : ''}`} aria-hidden="true">
      {done ? <svg viewBox="0 0 24 24"><path d="M5.5 12.5l4.5 4.5 8.5-10" /></svg> : number}
    </span>
  )
}
