import { useCallback } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import * as api from './api.js'
import { toInput, toUtc } from './dates.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { loadClass } from './teaching.js'
import { fieldProps, isWholeNumber, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

function checkDue(dueAt) {
  if (!dueAt) return 'dueMissing'
  if (new Date(dueAt) <= new Date()) return 'dueInPast'
}

const validate = ({ title, description, maxScore, dueAt, latePolicy, penaltyPercent }) => ({
  title: !title.trim() && 'assignmentTitleMissing',
  description: !description.trim() && 'taskMissing',
  maxScore: !isWholeNumber(maxScore, 1, 999) && 'maxScoreInvalid',
  dueAt: checkDue(dueAt),
  penaltyPercent: latePolicy === 'FIXED_PENALTY' && !isWholeNumber(penaltyPercent, 0, 50) && 'penaltyInvalid',
})

export default function AssignmentFormPage({ t, user }) {
  const { id, cohortId, assignmentId } = useParams()
  const load = useCallback(async () => {
    const { item, assignments } = await loadClass(id, cohortId, user)
    const assignment = assignments.find((one) => String(one.id) === assignmentId)
    if (assignmentId && !assignment) throw new api.ApiError('ASSIGNMENT_NOT_FOUND')
    return { item, assignment }
  }, [id, cohortId, assignmentId, user])
  const { data, error, reload } = useLoad(load)
  const classPage = `/teach/courses/${id}/classes/${cohortId}`

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />
  return (
    <main className="container form-page">
      <Link to={classPage} className="back"><bdi>{data.item.name}</bdi></Link>
      <PageTitle>{assignmentId ? t.teach.editAssignment : t.teach.newAssignment}</PageTitle>
      <AssignmentForm t={t} classPage={classPage} cohortId={cohortId} assignment={data.assignment} />
    </main>
  )
}

function AssignmentForm({ t, classPage, cohortId, assignment }) {
  const navigate = useNavigate()
  const text = t.teach
  const startValues = {
    title: assignment?.title ?? '',
    description: assignment?.description ?? '',
    maxScore: String(assignment?.maxScore ?? 100),
    dueAt: assignment ? toInput(assignment.dueAt) : '',
    latePolicy: assignment?.latePolicy ?? 'REJECT_LATE',
    penaltyPercent: String(assignment?.penaltyPercent ?? 10),
  }
  const form = useForm(startValues, validate, async (values) => {
    const details = {
      title: values.title.trim(),
      description: values.description.trim(),
      maxScore: Number(values.maxScore),
      dueAt: toUtc(values.dueAt),
      latePolicy: values.latePolicy,
      penaltyPercent: values.latePolicy === 'FIXED_PENALTY' ? Number(values.penaltyPercent) : null,
    }
    if (assignment) await api.updateAssignment(assignment.id, details)
    else await api.createAssignment(cohortId, details)
    navigate(assignment ? `${classPage}/assignments/${assignment.id}` : classPage)
  })
  const field = (name) => fieldProps(t, form, name)

  return (
    <Form t={t} form={form} submitText={assignment ? text.save : text.createAssignment} sendingText={text.saving}>
      {!assignment && <p className="answer-rule">{text.assignmentOnce}</p>}
      <Field {...field('title')} label={text.assignmentTitle} maxLength={200} />
      <Field {...field('description')} as="textarea" rows={10} dir="auto" maxLength={10_000} label={text.task} hint={text.marksHint} />
      <Field {...field('maxScore')} type="number" min={1} max={999} label={text.maxScore} />
      <Field {...field('dueAt')} type="datetime-local" label={text.dueAt} hint={text.dueHint} />
      <Field {...field('latePolicy')} as="select" label={text.latePolicy}>
        <option value="REJECT_LATE">{text.rejectLate}</option>
        <option value="FIXED_PENALTY">{text.fixedPenalty}</option>
      </Field>
      {form.values.latePolicy === 'FIXED_PENALTY' && (
        <Field {...field('penaltyPercent')} type="number" min={0} max={50} label={text.penalty} hint={text.penaltyHint} />
      )}
    </Form>
  )
}
