import { useState } from 'react'
import * as api from './api.js'
import { formatDate } from './dates.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageTitle from './PageTitle.jsx'
import PasswordForm from './PasswordForm.jsx'
import { checkName, checkPhone, cleanPhone, fieldProps, useForm } from './useForm.js'

export default function ProfilePage({ t, user, onSaved }) {
  const [form, setForm] = useState(null)
  const [message, setMessage] = useState(null)
  const text = t.profile

  function open(name) {
    setForm(name)
    setMessage(null)
  }

  function close(newMessage) {
    setForm(null)
    setMessage(newMessage)
  }

  function handleSaved(changedUser) {
    onSaved(changedUser)
    close('saved')
  }

  return (
    <main className="container form-page">
      <PageTitle>{text.title}</PageTitle>
      <p className="joined profile-saved" role="status">{message && text[message]}</p>
      {form === 'details' && <ProfileForm t={t} user={user} onSaved={handleSaved} />}
      {form === 'password' && (
        <PasswordForm t={t} user={user} onSaved={() => close('passwordSaved')} />
      )}
      {form && <button type="button" className="button quiet" onClick={() => close(null)}>{text.cancel}</button>}
      {!form && (
        <>
          <dl className="profile">
            <div><dt>{t.form.fullName}</dt><dd><bdi>{user.fullName}</bdi></dd></div>
            <div><dt>{t.form.email}</dt><dd><bdi dir="ltr">{user.email}</bdi></dd></div>
            <div><dt>{text.phone}</dt><dd>{user.phone ? <bdi dir="ltr">{user.phone}</bdi> : text.noPhone}</dd></div>
            <div><dt>{text.role}</dt><dd>{text.roles[user.role]}</dd></div>
            <div><dt>{text.since}</dt><dd>{formatDate(user.createdAt.slice(0, 10), t.locale)}</dd></div>
          </dl>
          <div className="actions">
            <button type="button" className="button" onClick={() => open('details')}>{text.edit}</button>
            <button type="button" className="button quiet" onClick={() => open('password')}>{text.changePassword}</button>
          </div>
        </>
      )}
    </main>
  )
}

const validate = ({ fullName, phone }) => ({ fullName: checkName(fullName), phone: checkPhone(phone) })

function ProfileForm({ t, user, onSaved }) {
  const text = t.profile
  const form = useForm({ fullName: user.fullName, phone: user.phone ?? '' }, validate, async (values) => {
    onSaved(await api.updateProfile({ fullName: values.fullName.trim(), phone: cleanPhone(values.phone) || null }))
  })

  return (
    <Form t={t} form={form} submitText={text.save} sendingText={text.saving}>
      <Field {...fieldProps(t, form, 'fullName')} label={t.form.fullName} autoComplete="name" maxLength={100} autoFocus />
      <Field {...fieldProps(t, form, 'phone')} type="tel" dir="ltr" label={t.form.phone} autoComplete="tel-national" />
      <p className="answer-rule soft">{text.emailStays}</p>
    </Form>
  )
}
