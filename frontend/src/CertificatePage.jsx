import { useCallback } from 'react'
import { useNavigate, useParams } from 'react-router'
import * as api from './api.js'
import { formatDate } from './dates.js'
import Field from './Field.jsx'
import Form from './Form.jsx'
import PageMessage from './PageMessage.jsx'
import PageTitle from './PageTitle.jsx'
import { fieldProps, useForm } from './useForm.js'
import { useLoad } from './useLoad.js'

const validate = ({ code }) => ({ code: !/^[A-Za-z0-9]{8}$/.test(code.trim()) && 'codeInvalid' })

export function CheckCertificatePage({ t }) {
  const navigate = useNavigate()
  const form = useForm({ code: '' }, validate, ({ code }) => navigate(`/certificates/${code.trim().toUpperCase()}`))
  return (
    <main className="container form-page">
      <PageTitle>{t.certificate.check}</PageTitle>
      <Form t={t} form={form} submitText={t.certificate.search} sendingText={t.certificate.search}>
        <Field
          {...fieldProps(t, form, 'code')}
          label={t.classes.certificate}
          hint={t.certificate.hint}
          dir="ltr"
          maxLength={8}
          autoComplete="off"
        />
      </Form>
    </main>
  )
}

export default function CertificatePage({ t }) {
  const { code } = useParams()
  const load = useCallback(() => api.getCertificate(code), [code])
  const { data, error, reload } = useLoad(load)

  if (error || !data) {
    const problem = error && error !== 'NETWORK' ? 'CERTIFICATE_NOT_FOUND' : error
    return <PageMessage t={t} error={problem} onRetry={reload} to="/certificates" back={t.certificate.check} />
  }
  return (
    <main className="container certificate-page">
      <article className="certificate">
        <p className="brand" dir="ltr">LMS Academy</p>
        <p>{t.certificate.says}</p>
        <PageTitle><bdi>{data.studentName}</bdi></PageTitle>
        <p>{t.certificate.passed}</p>
        <p className="certificate-course"><bdi>{data.courseTitle}</bdi></p>
        <dl>
          <div><dt>{t.classes.grade}</dt><dd><bdi dir="ltr">{data.finalGrade} / 100</bdi></dd></div>
          <div><dt>{t.certificate.date}</dt><dd>{formatDate(data.issuedAt.slice(0, 10), t.locale)}</dd></div>
          <div><dt>{t.classes.certificate}</dt><dd className="code" dir="ltr">{data.verificationCode}</dd></div>
        </dl>
      </article>
      <div className="actions">
        <button type="button" className="button" onClick={() => window.print()}>{t.certificate.print}</button>
      </div>
    </main>
  )
}
