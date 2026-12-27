import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import * as api from './api.js'
import { formatDateTime } from './dates.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTop from './PageTop.jsx'
import RichText from './RichText.jsx'
import { loadAnswers } from './teaching.js'
import { fieldProps, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

export default function GradePage({ t, user }) {
  const { id, cohortId, assignmentId, answerId } = useParams()
  const load = useCallback(() => loadAnswers(id, cohortId, assignmentId, user), [id, cohortId, assignmentId, user])
  const { data, error, reload, setData } = useLoad(load)
  const text = t.teach

  useEffect(() => { window.scrollTo(0, 0) }, [answerId])

  const answer = data?.answers.find((one) => String(one.id) === answerId)
  const problem = error ?? (data && !answer ? 'ANSWER_NOT_FOUND' : null)
  if (problem || !data) return <PageMessage t={t} error={problem} onRetry={reload} />

  const { course, item, assignment, answers } = data
  const answersPage = `/teach/courses/${id}/classes/${cohortId}/assignments/${assignmentId}`
  const next = answers.find((one) => one.status === 'SUBMITTED' && one.id !== answer.id)

  return (
    <main>
      <PageTop course={course.title} to={answersPage} back={assignment.title} title={answer.studentName}>
        <p className="course-facts">
          {t.assignments.sentOn} {formatDateTime(answer.submittedAt, t.locale)}
          {answer.late && ` · ${t.assignments.late}`}
        </p>
      </PageTop>

      <div className="container course-columns">
        <section aria-labelledby="answer-title">
          <h2 id="answer-title">{text.answer}</h2>
          <div className="lesson-content long-text" dir="auto">{answer.content}</div>
          <details className="task">
            <summary>{t.assignments.task}</summary>
            <RichText t={t} text={assignment.description} heading="h3" />
          </details>
        </section>

        <Grade
          key={answer.id}
          t={t}
          assignment={assignment}
          answer={answer}
          final={item.status === 'COMPLETED'}
          onSaved={(saved) => setData({ ...data, answers: answers.map((one) => (one.id === saved.id ? saved : one)) })}
        >
          {next
            ? <Link to={`${answersPage}/answers/${next.id}`} className="button">{text.nextAnswer}</Link>
            : <Link to={answersPage} className="button">{text.allGraded}</Link>}
        </Grade>
      </div>
    </main>
  )
}

function Grade({ t, assignment, answer, final, onSaved, children }) {
  const [editing, setEditing] = useState(false)
  const title = useRef(null)
  const graded = answer.status === 'GRADED'
  const text = t.teach

  function handleSaved(saved) {
    setEditing(false)
    onSaved(saved)
    title.current.focus() // the form is gone, keep the focus here
  }

  return (
    <section className="submission" aria-labelledby="grade-title">
      <h2 id="grade-title" ref={title} tabIndex={-1}>{text.grade}</h2>
      <div role="status">
        {graded && !editing && (
          <p className="score"><bdi dir="ltr">{answer.finalScore} / {assignment.maxScore}</bdi></p>
        )}
      </div>
      {graded && !editing && (
        <>
          {answer.score !== answer.finalScore && <p>{text.penaltyTaken(answer.score, assignment.penaltyPercent)}</p>}
          <h3>{t.assignments.feedback}</h3>
          <RichText t={t} text={answer.feedback} heading="h4" />
          <div className="actions">
            {!final && children}
            {!final && (
              <button type="button" className="button quiet" onClick={() => setEditing(true)}>{text.changeGrade}</button>
            )}
          </div>
        </>
      )}
      {final && <p>{graded ? text.gradesFinal : text.neverGraded}</p>}
      {!final && (!graded || editing) && (
        <GradeForm t={t} assignment={assignment} answer={answer} onSaved={handleSaved} />
      )}
    </section>
  )
}

function GradeForm({ t, assignment, answer, onSaved }) {
  const text = t.teach

  const isScore = (score) => /^\d{1,3}(\.\d{1,2})?$/.test(score) && Number(score) <= assignment.maxScore
  const validate = ({ score, feedback }) => ({
    score: !isScore(score) && 'scoreInvalid',
    feedback: !feedback.trim() && 'feedbackMissing',
  })

  const startValues = { score: String(answer.score ?? ''), feedback: answer.feedback ?? '' }
  const form = useForm(startValues, validate, async (values) => {
    onSaved(await api.gradeAnswer(answer.id, { score: Number(values.score), feedback: values.feedback.trim() }))
  })
  const draft = answer.aiFeedbackDraft

  return (
    <Form t={t} form={form} submitText={text.saveGrade} sendingText={text.saving}>
      {answer.late && assignment.latePolicy === 'FIXED_PENALTY' && (
        <p className="notice">{text.lateNotice(assignment.penaltyPercent)}</p>
      )}
      <Field
        {...fieldProps(t, form, 'score')}
        type="number"
        step="any"
        min={0}
        max={assignment.maxScore}
        label={text.score(assignment.maxScore)}
      />
      {draft && (
        <div className="draft">
          <h3>{text.aiDraft}</h3>
          <RichText t={t} text={draft} heading="h4" />
          <button
            type="button"
            className="link"
            onClick={() => form.change('feedback', [form.values.feedback.trim(), draft].filter(Boolean).join('\n\n'))}
          >
            {text.useDraft}
          </button>
        </div>
      )}
      <Field {...fieldProps(t, form, 'feedback')} as="textarea" rows={7} dir="auto" maxLength={10_000} label={text.feedback} />
    </Form>
  )
}
