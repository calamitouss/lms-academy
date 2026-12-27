import { Link } from 'react-router'
import Catalog from './Catalog.jsx'
import { formatShortDay } from './dates.js'
import LoopGame from './LoopGame.jsx'

export default function Landing({ t }) {
  const text = t.landing
  return (
    <main>
      <div className="hero">
        <div className="container">
          <h1>{text.title}</h1>
          <p>{text.text}</p>
          <div className="actions">
            <Link to="/signup" className="button">{t.login.signUp}</Link>
            <Link to="/courses" className="button quiet">{t.classes.seeCourses}</Link>
          </div>
          <LoopGame t={text.game} />
        </div>
      </div>
      <section className="subjects container" aria-labelledby="subjects-title">
        <div className="group-head">
          <h2 id="subjects-title">{text.subjects}</h2>
          <Link to="/courses" className="panel-link">{t.course.back}</Link>
        </div>
        <Catalog t={t} max={4} heading="h3" />
      </section>
      <ExampleClass t={t} />
    </main>
  )
}

function ExampleClass({ t }) {
  const text = t.landing.example
  return (
    <section className="example container" aria-labelledby="example-title">
      <div>
        <h2 id="example-title">{text.title}</h2>
        <p>{text.text}</p>
      </div>
      <ol className="schedule">
        <Moment when={formatShortDay('2027-01-06', t.locale)} title={text.start}><p>{text.startText}</p></Moment>
        <Moment when={text.anyDay} title={t.course.lessons}>
          <ul className="example-lessons" lang="en">
            {[['Variables', 10], ['Conditions', 15], ['Loops', 20]].map(([title, minutes]) => (
              <li key={title}><bdi>{title}</bdi> <span lang={t.locale.slice(0, 2)}>{minutes} {t.course.minutes}</span></li>
            ))}
          </ul>
        </Moment>
        <Moment when={formatShortDay('2027-02-01', t.locale)} title={text.homework}><p>{text.task}</p></Moment>
        <Moment when={formatShortDay('2027-02-03', t.locale)} title={text.graded}>
          <p className="score"><bdi dir="ltr">92 / 100</bdi></p>
          <blockquote>{text.feedback}</blockquote>
        </Moment>
        <Moment when={formatShortDay('2027-03-06', t.locale)} title={text.end}>
          <p>{text.endText} <bdi dir="ltr" className="code">7K2M9QXB</bdi></p>
        </Moment>
      </ol>
    </section>
  )
}

function Moment({ when, title, children }) {
  return (
    <li>
      <p className="when">{when}</p>
      <div>
        <h3>{title}</h3>
        {children}
      </div>
    </li>
  )
}
