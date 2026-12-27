import Field, { PasswordField } from './Field.jsx'
import Form from './Form.jsx'
import { checkEmail, checkName, checkNewPassword, checkPhone, cleanPhone, fieldProps, useForm } from './useForm.js'

const validate = ({ fullName, email, password, phone }) => ({
  fullName: checkName(fullName),
  email: checkEmail(email),
  password: checkNewPassword(password),
  phone: checkPhone(phone),
})

export default function AccountForm({ t, submitText, sendingText, forSomeoneElse, onSubmit }) {
  const form = useForm({ fullName: '', email: '', password: '', phone: '' }, validate, (values) =>
    onSubmit({
      fullName: values.fullName.trim(),
      email: values.email.trim(),
      password: values.password,
      phone: cleanPhone(values.phone) || null,
    }))

  const field = (name, autoComplete) => ({
    ...fieldProps(t, form, name),
    label: t.form[name],
    autoComplete: forSomeoneElse ? 'off' : autoComplete,
  })

  return (
    <Form t={t} form={form} submitText={submitText} sendingText={sendingText}>
      <Field {...field('fullName', 'name')} maxLength={100} />
      <Field {...field('email', 'username')} type="email" dir="ltr" maxLength={255} />
      <PasswordField {...field('password')} t={t} hint={t.signUp.passwordHint} autoComplete="new-password" />
      <Field {...field('phone', 'tel-national')} type="tel" dir="ltr" />
    </Form>
  )
}
