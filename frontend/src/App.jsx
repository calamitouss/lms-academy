import { useEffect, useState } from 'react'
import { Navigate, Route, Routes, useLocation, useNavigate } from 'react-router'
import * as api from './api.js'
import AdminClassPage from './AdminClassPage.jsx'
import AllAssignmentsPage from './AllAssignmentsPage.jsx'
import AnswersPage from './AnswersPage.jsx'
import AssignmentFormPage from './AssignmentFormPage.jsx'
import AssignmentPage from './AssignmentPage.jsx'
import AssignmentsPage from './AssignmentsPage.jsx'
import CatalogCoursePage from './CatalogCoursePage.jsx'
import CatalogPage from './CatalogPage.jsx'
import CertificatePage, { CheckCertificatePage } from './CertificatePage.jsx'
import CourseFormPage from './CourseFormPage.jsx'
import CoursePage from './CoursePage.jsx'
import CoursesPage from './CoursesPage.jsx'
import GlobeButton from './GlobeButton.jsx'
import GradePage from './GradePage.jsx'
import Header from './Header.jsx'
import Landing from './Landing.jsx'
import LessonFormPage from './LessonFormPage.jsx'
import LessonPage from './LessonPage.jsx'
import Login from './Login.jsx'
import MainPage from './MainPage.jsx'
import ManageCoursePage from './ManageCoursePage.jsx'
import NewClassPage from './NewClassPage.jsx'
import NewInstructorPage from './NewInstructorPage.jsx'
import NotFoundPage from './NotFoundPage.jsx'
import ProfilePage from './ProfilePage.jsx'
import SignUp from './SignUp.jsx'
import { strings } from './strings.js'
import TeachClassPage from './TeachClassPage.jsx'
import ThemeButton from './ThemeButton.jsx'
import { openFrom } from './theme.js'
import VisitorPage from './VisitorPage.jsx'

const LANGUAGE = 'chosenLanguage'
const THEME = 'chosenTheme' // public/theme.js reads it too

const NEED_LOGIN = ['/login', '/profile', '/assignments', '/classes/*', '/courses/:id/lessons/*', '/teach/*', '/admin/*']

export default function App() {
  const [language, setLanguage] = useState(localStorage.getItem(LANGUAGE) ?? 'en')
  const [theme, setTheme] = useState(document.documentElement.dataset.theme)
  const [user, setUser] = useState(null)
  const [checking, setChecking] = useState(true)
  const t = strings[language]
  const navigate = useNavigate()

  useEffect(() => {
    document.documentElement.lang = language
    document.documentElement.dir = language === 'ar' ? 'rtl' : 'ltr'
  }, [language])

  useEffect(() => {
    api.onSessionEnd(() => setUser(null))
    api.restoreSession().then((restoredUser) => {
      setUser(restoredUser)
      setChecking(false)
    })
  }, [])

  function switchLanguage() {
    const other = language === 'ar' ? 'en' : 'ar'
    setLanguage(other)
    localStorage.setItem(LANGUAGE, other)
  }

  function switchTheme(event) {
    const other = theme === 'dark' ? 'light' : 'dark'
    localStorage.setItem(THEME, other)
    openFrom(event.currentTarget, () => {
      document.documentElement.dataset.theme = other
      setTheme(other)
    })
  }

  function handleLogout() {
    setUser(null)
    api.logout()
    navigate('/')
  }

  const topButtons = (
    <>
      <ThemeButton t={t} theme={theme} onSwitch={switchTheme} />
      <GlobeButton label={t.otherLanguage} lang={language === 'ar' ? 'en' : 'ar'} onSwitch={switchLanguage} />
    </>
  )

  if (checking) return <p className="loading" role="status">{t.loading}</p>
  if (!user) {
    const visitorPage = (page) => <VisitorPage t={t} topButtons={topButtons}>{page}</VisitorPage>
    return (
      <Routes>
        <Route path="/" element={visitorPage(<Landing t={t} />)} />
        <Route path="/courses" element={visitorPage(<CatalogPage t={t} />)} />
        <Route path="/courses/:id" element={visitorPage(<CatalogCoursePage t={t} />)} />
        <Route path="/certificates" element={visitorPage(<CheckCertificatePage t={t} />)} />
        <Route path="/certificates/:code" element={visitorPage(<CertificatePage t={t} />)} />
        <Route
          path="/signup"
          element={
            <SignUp
              t={t}
              topButtons={topButtons}
              onSignUp={async (details) => setUser(await api.signUp(details))}
            />
          }
        />
        {NEED_LOGIN.map((path) => (
          <Route
            key={path}
            path={path}
            element={
              <Login
                t={t}
                topButtons={topButtons}
                onLogin={async (email, password) => setUser(await api.login(email, password))}
              />
            }
          />
        ))}
        <Route path="*" element={visitorPage(<NotFoundPage t={t} />)} />
      </Routes>
    )
  }
  const pageProps = { t, user }
  return (
    <>
      <Header t={t} user={user} topButtons={topButtons} onLogout={handleLogout} />
      <Routes>
        <Route path="/" element={<MainPage {...pageProps} />} />
        <Route path="/profile" element={<ProfilePage {...pageProps} onSaved={setUser} />} />
        <Route path="/courses" element={<CoursesPage {...pageProps} />} />
        {user.role !== 'ADMIN' && <Route path="/assignments" element={<AllAssignmentsPage {...pageProps} />} />}
        <Route path="/courses/:id" element={<CoursePage {...pageProps} />} />
        <Route path="/courses/:id/lessons/:lessonId" element={<LessonPage {...pageProps} />} />
        {user.role === 'STUDENT' && (
          <>
            <Route path="/classes/:cohortId/assignments" element={<AssignmentsPage {...pageProps} />} />
            <Route path="/classes/:cohortId/assignments/:assignmentId" element={<AssignmentPage {...pageProps} />} />
          </>
        )}
        {user.role !== 'STUDENT' && (
          <>
            <Route path="/teach/courses/new" element={<CourseFormPage key="new" {...pageProps} />} />
            <Route path="/teach/courses/:id" element={<ManageCoursePage {...pageProps} />} />
            <Route path="/teach/courses/:id/edit" element={<CourseFormPage key="edit" {...pageProps} />} />
            <Route path="/teach/courses/:id/lessons/new" element={<LessonFormPage key="new" {...pageProps} />} />
            <Route path="/teach/courses/:id/lessons/:lessonId/edit" element={<LessonFormPage key="edit" {...pageProps} />} />
          </>
        )}
        {user.role === 'INSTRUCTOR' && (
          <Route path="/teach/courses/:id/classes/:cohortId">
            <Route index element={<TeachClassPage {...pageProps} />} />
            <Route path="assignments/new" element={<AssignmentFormPage key="new" {...pageProps} />} />
            <Route path="assignments/:assignmentId/edit" element={<AssignmentFormPage key="edit" {...pageProps} />} />
            <Route path="assignments/:assignmentId" element={<AnswersPage {...pageProps} />} />
            <Route path="assignments/:assignmentId/answers/:answerId" element={<GradePage {...pageProps} />} />
          </Route>
        )}
        {user.role === 'ADMIN' && (
          <>
            <Route path="/admin/classes/new" element={<NewClassPage {...pageProps} />} />
            <Route path="/admin/classes/:cohortId" element={<AdminClassPage {...pageProps} />} />
            <Route path="/admin/instructors/new" element={<NewInstructorPage {...pageProps} />} />
          </>
        )}
        <Route path="/certificates" element={<CheckCertificatePage t={t} />} />
        <Route path="/certificates/:code" element={<CertificatePage t={t} />} />
        {['/login', '/signup'].map((path) => <Route key={path} path={path} element={<AfterLogin />} />)}
        <Route path="*" element={<NotFoundPage t={t} />} />
      </Routes>
    </>
  )
}

function AfterLogin() {
  const { state } = useLocation()
  return <Navigate to={state?.from ?? '/'} replace />
}
