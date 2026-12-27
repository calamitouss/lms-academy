import Cover from './Cover.jsx'
import PageTitle from './PageTitle.jsx'
import VisitorHeader from './VisitorHeader.jsx'

export default function AuthPage({ topButtons, title, course, children }) {
  return (
    <>
      <VisitorHeader topButtons={topButtons} />
      <div className="auth-page">
        <main className="auth">
          <PageTitle>{title}</PageTitle>
          {children}
        </main>
        <Cover title={course} />
      </div>
    </>
  )
}
