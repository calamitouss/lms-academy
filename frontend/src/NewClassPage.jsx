import { Link, useNavigate } from 'react-router'
import * as api from './api.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import LoadError from './LoadError.jsx'
import PageTitle from './PageTitle.jsx'
import { fieldProps, isWholeNumber, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

function checkEnd(startDate, endDate) {
  if (!endDate) return 'dateMissing'
  if (startDate && endDate <= startDate) return 'endTooEarly'
  if (new Date(endDate) <= new Date()) return 'endInPast'
}

const validate = ({ courseId, name, startDate, endDate, capacity }) => ({
  courseId: !courseId && 'courseMissing',
  name: !name.trim() && 'classNameMissing',
  startDate: !startDate && 'dateMissing',
  endDate: checkEnd(startDate, endDate),
  capacity: !isWholeNumber(capacity, 1, 200) && 'seatsInvalid',
})

export default function NewClassPage({ t }) {
  const { data: courses, error, reload } = useLoad(api.getAllCourses)
  const navigate = useNavigate()
  const text = t.admin

  const emptyValues = { courseId: '', name: '', startDate: '', endDate: '', capacity: '' }
  const form = useForm(emptyValues, validate, async (values) => {
    const created = await api.createClass({
      ...values,
      name: values.name.trim(),
      courseId: Number(values.courseId),
      capacity: Number(values.capacity),
    })
    navigate(`/admin/classes/${created.id}`)
  })
  const field = (name) => fieldProps(t, form, name)

  return (
    <main className="container form-page">
      <Link to="/" className="back">{text.classes}</Link>
      <PageTitle>{text.newClass}</PageTitle>
      {error && <LoadError t={t} code={error} onRetry={reload} />}
      {!error && !courses && <p role="status">{t.loading}</p>}
      {!error && courses?.length === 0 && <p>{text.noCourses}</p>}
      {!error && courses?.length > 0 && (
        <Form t={t} form={form} submitText={text.createClass} sendingText={text.creating}>
          <Field {...field('courseId')} as="select" label={text.course}>
            <option value="">{text.chooseCourse}</option>
            {courses.map((course) => <option key={course.id} value={course.id}>{course.title}</option>)}
          </Field>
          <Field {...field('name')} label={text.className} hint={text.classNameHint} maxLength={150} />
          <div className="field-pair">
            <Field {...field('startDate')} type="date" label={text.startDate} />
            <Field {...field('endDate')} type="date" label={text.endDate} />
          </div>
          <Field {...field('capacity')} type="number" min={1} max={200} label={text.seats} hint={text.seatsHint} />
        </Form>
      )}
    </main>
  )
}
