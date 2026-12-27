import { Link, useLocation } from 'react-router'
import AccountForm from './AccountForm.jsx'
import AuthPage from './AuthPage.jsx'

export default function SignUp({ t, topButtons, onSignUp }) {
  const { state } = useLocation()
  return (
    <AuthPage topButtons={topButtons} title={t.signUp.title} course="Spring Boot">
      <AccountForm t={t} submitText={t.signUp.submit} sendingText={t.signUp.sending} onSubmit={onSignUp} />
      <p className="other-page">{t.signUp.haveAccount} <Link to="/login" state={state}>{t.login.submit}</Link></p>
    </AuthPage>
  )
}
