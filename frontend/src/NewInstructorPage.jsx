import { useState } from 'react'
import { Link } from 'react-router'
import AccountForm from './AccountForm.jsx'
import * as api from './api.js'
import PageTitle from './PageTitle.jsx'

export default function NewInstructorPage({ t }) {
  const [created, setCreated] = useState(null)
  const text = t.admin

  async function create(details) {
    try {
      setCreated(await api.createInstructor(details))
    } catch (problem) {
      // the usual message says "log in instead"
      if (problem.code === 'EMAIL_ALREADY_EXISTS') throw new api.ApiError('EMAIL_TAKEN')
      throw problem
    }
  }

  return (
    <main className="container form-page">
      <Link to="/" className="back">{text.classes}</Link>
      <PageTitle>{text.newInstructor}</PageTitle>
      <div role="status">
        {created && (
          <>
            <p className="joined">{text.instructorReady}</p>
            <p><bdi>{created.fullName}</bdi> (<bdi dir="ltr">{created.email}</bdi>). {text.tellInstructor}</p>
          </>
        )}
      </div>
      {created ? (
        <button type="button" className="button" onClick={() => setCreated(null)}>{text.addAnother}</button>
      ) : (
        <AccountForm t={t} forSomeoneElse submitText={text.createInstructor} sendingText={text.creating} onSubmit={create} />
      )}
    </main>
  )
}
