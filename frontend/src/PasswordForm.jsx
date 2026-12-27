import * as api from './api.js'
import { PasswordField } from './Field.jsx'
import Form from './Form.jsx'
import { checkNewPassword, fieldProps, useForm } from './useForm.js'

const validate = ({ currentPassword, newPassword }) => ({
  currentPassword: !currentPassword && 'currentPasswordMissing',
  newPassword: checkNewPassword(newPassword) ?? (newPassword === currentPassword && 'passwordSame'),
})

export default function PasswordForm({ t, user, onSaved }) {
  const text = t.profile
  const form = useForm({ currentPassword: '', newPassword: '' }, validate, async (values) => {
    await api.changePassword(values)
    onSaved()
  })

  return (
    <Form t={t} form={form} submitText={text.changePassword} sendingText={text.saving}>
      {/* tells the browser which saved password to change */}
      <input type="text" autoComplete="username" value={user.email} readOnly hidden />
      <PasswordField
        {...fieldProps(t, form, 'currentPassword')}
        t={t}
        label={text.currentPassword}
        autoComplete="current-password"
        autoFocus
      />
      <PasswordField
        {...fieldProps(t, form, 'newPassword')}
        t={t}
        label={text.newPassword}
        hint={t.signUp.passwordHint}
        autoComplete="new-password"
      />
      <p className="answer-rule soft">{text.otherDevices}</p>
    </Form>
  )
}
