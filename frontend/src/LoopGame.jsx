import { useState } from 'react'

const GOAL = 15
const MAX_STEPS = 7

export default function LoopGame({ t }) {
  const [steps, setSteps] = useState(3)
  const [played, setPlayed] = useState(false)
  const columns = Array.from({ length: steps }, (_, index) => index + 1)
  const total = columns.reduce((sum, blocks) => sum + blocks, 0)
  const solved = total === GOAL

  let message = t.right
  if (total < GOAL) message = t.more(GOAL - total)
  if (total > GOAL) message = t.less(total - GOAL)

  const delay = (column, block) => `${(played ? 0 : 300 + column * 160) + block * 50}ms`

  return (
    <section className={solved ? 'game solved' : 'game'} aria-labelledby="game-title">
      <div className="stairs">
        <h2 id="game-title">{t.task}</h2>
        {columns.map((blocks) => (
          <div key={blocks} className="stair" style={{ '--column': blocks }} aria-hidden="true">
            {/* the top block falls last */}
            {Array.from({ length: blocks }, (_, index) => (
              <span key={blocks - index} style={{ animationDelay: delay(blocks, blocks - index) }} />
            ))}
          </div>
        ))}
      </div>
      <div>
        <pre dir="ltr"><code>
          {'for (int step = 1; step <= '}<mark key={steps}>{steps}</mark>{'; step++) {\n  stack(step);\n}'}
        </code></pre>
        <label htmlFor="steps" className="visually-hidden">{t.steps}</label>
        <input
          id="steps"
          type="range"
          min="1"
          max={MAX_STEPS}
          value={steps}
          onChange={(event) => {
            setPlayed(true)
            setSteps(Number(event.target.value))
          }}
        />
        <p role="status"><strong>{t.count(total)}</strong> {message}</p>
      </div>
    </section>
  )
}
