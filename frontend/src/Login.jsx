import { Link, useLocation } from 'react-router'
import AuthPage from './AuthPage.jsx'
import Field, { PasswordField } from './Field.jsx'
import Form from './Form.jsx'
import { checkEmail, fieldProps, useForm } from './useForm.js'

const validate = ({ email, password }) => ({
  email: checkEmail(email),
  password: !password && 'passwordMissing',
})

export default function Login({ t, topButtons, onLogin }) {
  const { state } = useLocation()
  const form = useForm({ email: '', password: '' }, validate, ({ email, password }) =>
    onLogin(email.trim(), password))

  return (
    <AuthPage topButtons={topButtons} title={t.login.title} course="SQL">
      <Form t={t} form={form} submitText={t.login.submit} sendingText={t.login.sending}>
        <Field {...fieldProps(t, form, 'email')} type="email" dir="ltr" label={t.form.email} autoComplete="username" />
        <PasswordField {...fieldProps(t, form, 'password')} t={t} label={t.form.password} autoComplete="current-password" />
      </Form>
      <p className="other-page">{t.login.newHere} <Link to="/signup" state={state}>{t.login.signUp}</Link></p>
    </AuthPage>
  )
}
