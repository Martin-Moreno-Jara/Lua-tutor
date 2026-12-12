import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App'

const EXAMPLE = 'print("hola")\nprint("mundo")\nsaludo = "listo"\n'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App initialCode={EXAMPLE} />
  </StrictMode>,
)
