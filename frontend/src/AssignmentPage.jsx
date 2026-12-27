import { useParams } from 'react-router'
import * as api from './api.js'
import { formatDateTime } from './dates.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import RichText from './RichText.jsx'
import { getState, useAssignments } from './useAssignments.js'
import { fieldProps, useForm } from './useForm.js'

export default function AssignmentPage({ t }) {
  const { cohortId, assignmentId } = useParams()
  const { data, error, reload, addSubmission } = useAssignments(cohortId)

  const assignment = data?.assignments.find((item) => String(item.id) === assignmentId)
  const problem = error ?? (data && !assignment ? 'ASSIGNMENT_NOT_FOUND' : null)
  if (problem || !data) {
    return (
      <PageMessage
        t={t}
        error={problem}
        onRetry={reload}
        to={error ? '/' : `/classes/${cohortId}/assignments`}
        back={error ? t.classes.title : t.assignments.title}
      />
    )
  }

  const submission = data.submissions.find((item) => item.assignmentId === assignment.id)
  const state = getState(assignment, submission, data.myClass)
  const text = t.assignments

  return (
    <main>
      <PageTop course={data.myClass.courseTitle} to={`/classes/${cohortId}/assignments`} back={text.title} title={assignment.title}>
        <p className="course-facts">
          <span>{text.due} {formatDateTime(assignment.dueAt, t.locale)}</span>
          <span>{text.worth(assignment.maxScore)}</span>
        </p>
      </PageTop>

      <div className="container course-columns">
        <section aria-labelledby="task-title">
          <h2 id="task-title">{text.task}</h2>
          <RichText t={t} text={assignment.description} heading="h3" />
        </section>

        <section aria-labelledby="answer-title">
          <h2 id="answer-title">{text.answer}</h2>
          {submission && <Submission t={t} assignment={assignment} submission={submission} />}
          {state === 'missed' && <p>{data.myClass.status === 'ACTIVE' ? text.missed : text.classOver}</p>}
          {(state === 'open' || state === 'late') && (
            <AnswerForm
              t={t}
              assignment={assignment}
              late={state === 'late'}
              onSent={addSubmission}
            />
          )}
        </section>
      </div>
    </main>
  )
}

function AnswerForm({ t, assignment, late, onSent }) {
  const text = t.assignments
  const validate = ({ content }) => ({ content: !content.trim() && 'answerMissing' })
  const form = useForm({ content: '' }, validate, async ({ content }) => {
    onSent(await api.submitAnswer(assignment.id, content.trim()))
  })

  let lateRule = text.noLate
  if (assignment.latePolicy === 'FIXED_PENALTY') {
    lateRule = late ? text.lateNow(assignment.penaltyPercent) : text.latePenalty(assignment.penaltyPercent)
  }

  return (
    <Form t={t} form={form} submitText={text.send} sendingText={text.sending}>
      <p className={late ? 'notice' : 'answer-rule'}>{lateRule}</p>
      <Field {...fieldProps(t, form, 'content')} as="textarea" rows={7} dir="auto" maxLength={20_000} label={text.answerLabel} hint={text.once} />
    </Form>
  )
}

function Submission({ t, assignment, submission }) {
  const text = t.assignments
  const graded = submission.status === 'GRADED'
  const lostPoints = graded && submission.score !== submission.finalScore

  return (
    <div className="submission">
      <div role="status">
        {graded
          ? <p className="score"><bdi dir="ltr">{submission.finalScore} / {assignment.maxScore}</bdi></p>
          : <p className="joined">{text.waiting}</p>}
      </div>
      {lostPoints && <p>{text.lostPoints(submission.score, assignment.penaltyPercent)}</p>}
      {graded && submission.feedback && (
        <>
          <h3>{text.feedback}</h3>
          <RichText t={t} text={submission.feedback} heading="h4" />
        </>
      )}
      <h3>{text.sentAnswer}</h3>
      <p className="long-text" dir="auto">{submission.content}</p>
      <p className="soft">
        {text.sentOn} {formatDateTime(submission.submittedAt, t.locale)}{submission.late && ` · ${text.late}`}
      </p>
    </div>
  )
}
