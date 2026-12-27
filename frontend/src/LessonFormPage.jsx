import { useCallback } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import * as api from './api.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { loadCourse } from './teaching.js'
import { fieldProps, isWholeNumber, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

const validate = ({ title, content, durationMinutes }) => ({
  title: !title.trim() && 'lessonTitleMissing',
  content: !content.trim() && 'contentMissing',
  durationMinutes: !isWholeNumber(durationMinutes, 1, 999) && 'minutesInvalid',
})

export default function LessonFormPage({ t, user }) {
  const { id, lessonId } = useParams()
  const load = useCallback(async () => {
    const { course } = await loadCourse(id, user)
    const lesson = course.lessons.find((item) => String(item.id) === lessonId)
    if (lessonId && !lesson) throw new api.ApiError('LESSON_NOT_FOUND')
    return { course, lesson }
  }, [id, lessonId, user])
  const { data, error, reload } = useLoad(load)

  if (error || !data) return <PageMessage t={t} error={error} onRetry={reload} />
  return (
    <main className="container form-page">
      <Link to={`/teach/courses/${id}`} className="back"><bdi>{data.course.title}</bdi></Link>
      <PageTitle>{lessonId ? t.teach.editLesson : t.teach.addLesson}</PageTitle>
      <LessonForm t={t} courseId={id} lesson={data.lesson} />
    </main>
  )
}

function LessonForm({ t, courseId, lesson }) {
  const navigate = useNavigate()
  const text = t.teach
  const startValues = {
    title: lesson?.title ?? '',
    content: lesson?.content ?? '',
    durationMinutes: String(lesson?.durationMinutes ?? ''),
  }
  const form = useForm(startValues, validate, async (values) => {
    const details = {
      title: values.title.trim(),
      content: values.content.trim(),
      durationMinutes: Number(values.durationMinutes),
    }
    if (lesson) {
      await api.updateLesson(courseId, lesson.id, { ...details, orderIndex: lesson.orderIndex })
    } else {
      // another tab may have added a lesson
      const { lessons } = await api.getCourse(courseId)
      await api.addLesson(courseId, { ...details, orderIndex: (lessons.at(-1)?.orderIndex ?? 0) + 1 })
    }
    navigate(`/teach/courses/${courseId}`)
  })
  const field = (name) => fieldProps(t, form, name)

  return (
    <Form t={t} form={form} submitText={lesson ? text.save : text.addLesson} sendingText={text.saving}>
      <Field {...field('title')} label={text.lessonTitle} maxLength={200} />
      <Field {...field('content')} as="textarea" rows={18} dir="auto" maxLength={50_000} label={text.content} hint={text.marksHint} />
      <Field {...field('durationMinutes')} type="number" min={1} max={999} label={text.minutes} />
    </Form>
  )
}
