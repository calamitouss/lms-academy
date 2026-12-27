import { useCallback, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import * as api from './api.js'
import ConfirmDialog from './ConfirmDialog.jsx'
import { formatDateTime } from './dates.js'
import LoadError from './LoadError.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import RichText from './RichText.jsx'
import { loadAnswers } from './teaching.js'
import { useLoad } from './useLoad.js'

export default function AnswersPage({ t, user }) {
  const { id, cohortId, assignmentId } = useParams()
  const load = useCallback(() => loadAnswers(id, cohortId, assignmentId, user), [id, cohortId, assignmentId, user])
  const { data, error, reload } = useLoad(load)
  const text = t.teach

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />

  const { course, item, assignment, answers } = data
  const toGrade = answers.filter((answer) => answer.status === 'SUBMITTED')
  const graded = answers.filter((answer) => answer.status === 'GRADED')
  const over = item.status === 'COMPLETED'
  return (
    <main>
      <PageTop course={course.title} to={`/teach/courses/${id}/classes/${cohortId}`} back={item.name} title={assignment.title}>
        <p className="course-facts">
          <span>{t.assignments.due} {formatDateTime(assignment.dueAt, t.locale)}</span>
          <span>{t.assignments.worth(assignment.maxScore)}</span>
          <span>
            {assignment.latePolicy === 'FIXED_PENALTY' ? text.lateLoses(assignment.penaltyPercent) : t.assignments.noLate}
          </span>
        </p>
      </PageTop>

      <div className="container admin-class">
        <section aria-labelledby="answers-title">
          <h2 id="answers-title">{text.answers}</h2>
          {answers.length === 0 && <p>{text.noAnswers}</p>}
          {answers.length > 0 && (
            <>
              <p>{text.gradedCount(graded.length, answers.length)}</p>
              {toGrade.length > 0 && !over && (
                <AiDrafts t={t} assignmentId={assignment.id} onDone={reload} />
              )}
              <ul className="course-list answers">
                {[...toGrade, ...graded].map((answer) => (
                  <li key={answer.id}>
                    <h3>
                      <Link to={`/teach/courses/${id}/classes/${cohortId}/assignments/${assignmentId}/answers/${answer.id}`}>
                        <bdi>{answer.studentName}</bdi>
                      </Link>
                    </h3>
                    <p className="soft">
                      {t.assignments.sentOn} {formatDateTime(answer.submittedAt, t.locale)}
                      {answer.late && ` · ${t.assignments.late}`}
                    </p>
                    <p className="level">
                      {answer.status === 'GRADED'
                        ? <bdi dir="ltr" className="joined">{answer.finalScore} / {assignment.maxScore}</bdi>
                        : over ? text.notGraded : text.toGrade}
                    </p>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>

        <section aria-labelledby="task-title">
          <h2 id="task-title">{t.assignments.task}</h2>
          <RichText t={t} text={assignment.description} heading="h3" />
          {answers.length === 0 && !over && (
            <ChangeAssignment t={t} assignment={assignment} classPage={`/teach/courses/${id}/classes/${cohortId}`} />
          )}
        </section>
      </div>
    </main>
  )
}

function ChangeAssignment({ t, assignment, classPage }) {
  const [asking, setAsking] = useState(false)
  const navigate = useNavigate()

  async function remove() {
    await api.deleteAssignment(assignment.id)
    navigate(classPage)
  }

  return (
    <div className="actions">
      <Link to={`${classPage}/assignments/${assignment.id}/edit`} className="button quiet">{t.teach.editAssignment}</Link>
      <button type="button" className="button quiet" onClick={() => setAsking(true)}>{t.teach.deleteAssignment.button}</button>
      {asking && <ConfirmDialog t={t} text={t.teach.deleteAssignment} onConfirm={remove} onCancel={() => setAsking(false)} />}
    </div>
  )
}

function AiDrafts({ t, assignmentId, onDone }) {
  const [sending, setSending] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const text = t.teach

  async function write() {
    if (sending) return
    setSending(true)
    setResult(null)
    setError(null)
    try {
      setResult(await api.writeAiDrafts(assignmentId))
      onDone()
    } catch (problem) {
      setError(problem.code)
    }
    setSending(false)
  }

  return (
    <div className="ai-drafts">
      <button type="button" className="button quiet" aria-disabled={sending} onClick={write}>
        {sending ? text.aiWriting : text.aiButton}
      </button>
      <p className="soft">{text.aiHint}</p>
      <div role="status">
        {result?.succeeded > 0 && <p className="joined">{text.aiDone(result.succeeded)}</p>}
        {result?.failed > 0 && <p className="field-error">{result.succeeded ? text.aiSomeFailed(result.failed) : text.aiOff}</p>}
      </div>
      {error && <LoadError t={t} code={error} />}
    </div>
  )
}
