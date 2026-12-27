import { useState } from 'react'
import * as api from './api.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import RichText from './RichText.jsx'
import { fieldProps, useForm } from './useForm.js'

const validate = ({ question }) => ({ question: !question.trim() && 'questionMissing' })

// the answers are not saved
export default function AskAi({ t, lessonId }) {
  const [answers, setAnswers] = useState([])
  return (
    <section className="ask" aria-labelledby="ask-title">
      <h2 id="ask-title">{t.ask.title}</h2>
      <AskForm
        key={answers.length}
        t={t}
        lessonId={lessonId}
        onAnswer={(answer) => setAnswers([answer, ...answers])}
      />
      <div role="status">
        {answers.map((item, index) => (
          <div key={answers.length - index} className="ask-answer">
            <h3 dir="auto">{item.question}</h3>
            <RichText t={t} text={item.answer} heading="h4" />
          </div>
        ))}
      </div>
    </section>
  )
}

function AskForm({ t, lessonId, onAnswer }) {
  const text = t.ask
  const form = useForm({ question: '' }, validate, async ({ question }) => {
    onAnswer(await api.askAboutLesson(lessonId, question.trim()))
  })

  return (
    <Form t={t} form={form} submitText={text.send} sendingText={text.sending}>
      <Field {...fieldProps(t, form, 'question')} as="textarea" rows={3} dir="auto" maxLength={1000} label={text.label} hint={text.hint} />
    </Form>
  )
}
