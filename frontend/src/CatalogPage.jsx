import Catalog from './Catalog.jsx'
import PageTitle from './PageTitle.jsx'

export default function CatalogPage({ t }) {
  return (
    <main className="container catalog">
      <PageTitle>{t.courses.title}</PageTitle>
      <Catalog t={t} />
    </main>
  )
}
