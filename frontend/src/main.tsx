import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import hello from '@fixtures/hello.json'
import helloCode from '@fixtures/hello.lua?raw'
import App from './App'
import type { Trace } from './trace'

// Provisional: hasta la tarea 1.3 la traza sale de una fixture, no del backend.
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App code={helloCode} trace={hello as unknown as Trace} />
  </StrictMode>,
)
