import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import '@fontsource-variable/aleo'
import '@fontsource-variable/figtree'
import '@fontsource-variable/alexandria'
import './index.css'
import App from './App.jsx'
import ErrorScreen from './ErrorScreen.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ErrorScreen>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </ErrorScreen>
  </StrictMode>,
)
