import { useCallback } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import * as api from './api.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { coursesAddress, loadCourse } from './teaching.js'
import { fieldProps, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

const LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED']

// ، is the Arabic comma
const splitTags = (tags) => tags.split(/[,،]/).map((tag) => tag.trim()).filter(Boolean)

function checkTags(tags) {
  if (tags.length > 10) return 'tagsMany'
  if (tags.some((tag) => tag.length > 50)) return 'tagLong'
}

export default function CourseFormPage({ t, user }) {
  const { id } = useParams()
  const load = useCallback(async () => {
    const [managed, published, instructors] = await Promise.all([
      id ? loadCourse(id, user) : null,
      api.getAllCourses(),
      !id && user.role === 'ADMIN' ? api.getInstructors() : null,
    ])
    return { course: managed?.course, published, instructors }
  }, [id, user])
  const { data, error, reload } = useLoad(load)

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />
  return (
    <main className="container form-page">
      <Link to={id ? `/teach/courses/${id}` : coursesAddress(user)} className="back">
        {id ? <bdi>{data.course.title}</bdi> : (user.role === 'ADMIN' ? t.courses.title : t.teach.myCourses)}
      </Link>
      <PageTitle>{id ? t.teach.editCourse : t.teach.newCourse}</PageTitle>
      <CourseForm t={t} {...data} />
    </main>
  )
}

function CourseForm({ t, course, published, instructors }) {
  const navigate = useNavigate()
  const text = t.teach
  const required = course?.prerequisite

  // the current one may be archived, so it is not in the list
  const choices = published.filter((item) => item.id !== course?.id)
  if (required && !choices.some((item) => item.id === required.id)) choices.unshift(required)

  const validate = ({ title, description, level, tags, instructorId }) => ({
    instructorId: instructors && !instructorId && 'instructorMissing',
    title: title.trim().length < 3 && 'titleShort',
    description: !description.trim() && 'descriptionMissing',
    level: !level && 'levelMissing',
    tags: checkTags(splitTags(tags)),
  })

  const startValues = {
    title: course?.title ?? '',
    description: course?.description ?? '',
    level: course?.level ?? '',
    prerequisiteId: String(required?.id ?? ''),
    tags: course?.tags.join(', ') ?? '',
    instructorId: '',
  }
  const form = useForm(startValues, validate, async (values) => {
    const details = {
      title: values.title.trim(),
      description: values.description.trim(),
      level: values.level,
      prerequisiteId: Number(values.prerequisiteId) || null,
      tags: splitTags(values.tags),
      instructorId: Number(values.instructorId) || null,
    }
    try {
      const saved = course ? await api.updateCourse(course.id, details) : await api.createCourse(details)
      navigate(`/teach/courses/${saved.id}`)
    } catch (problem) {
      // A needs B and B needs A
      if (problem.code === 'VALIDATION_FAILED' && details.prerequisiteId) throw new api.ApiError('PREREQUISITE_CIRCLE')
      throw problem
    }
  })
  const field = (name) => fieldProps(t, form, name)

  return (
    <Form t={t} form={form} submitText={course ? text.save : text.createCourse} sendingText={text.saving}>
      {instructors && (
        <Field {...field('instructorId')} as="select" label={text.instructor}>
          <option value="">{text.chooseInstructor}</option>
          {instructors.map((person) => <option key={person.id} value={person.id}>{person.fullName} ({person.email})</option>)}
        </Field>
      )}
      <Field {...field('title')} label={text.courseTitle} maxLength={150} />
      <Field {...field('description')} as="textarea" rows={5} dir="auto" maxLength={5000} label={text.description} />
      <Field {...field('level')} as="select" label={t.courses.level}>
        <option value="">{text.chooseLevel}</option>
        {LEVELS.map((level) => <option key={level} value={level}>{t.courses.levels[level]}</option>)}
      </Field>
      <Field {...field('prerequisiteId')} as="select" label={text.prerequisite} hint={text.prerequisiteHint}>
        <option value="">{text.noPrerequisite}</option>
        {choices.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}
      </Field>
      <Field {...field('tags')} label={text.tags} hint={text.tagsHint} />
    </Form>
  )
}
