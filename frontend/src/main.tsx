import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import hello from '@fixtures/hello.json'
import App from './App'
import type { Trace } from './trace'

// Provisional: hasta la tarea 1.3 la traza sale de una fixture, no del backend.
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App trace={hello as unknown as Trace} />
  </StrictMode>,
)
