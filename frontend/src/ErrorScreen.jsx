import { Component } from 'react'
import { strings } from './strings.js'

// React only has this for classes
export default class ErrorScreen extends Component {
  state = { broken: false }

  static getDerivedStateFromError() {
    return { broken: true }
  }

  render() {
    if (!this.state.broken) return this.props.children
    const t = strings[document.documentElement.lang] ?? strings.en
    return (
      <main className="container form-page" role="alert">
        <h1>{t.errors.UNKNOWN}</h1>
        <a href="/" className="button">{t.teach.home}</a>
      </main>
    )
  }
}
