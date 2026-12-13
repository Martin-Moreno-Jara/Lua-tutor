import { useState } from 'react'
import type { Trace } from '../../lib/trace'
import { BackendError, fetchTrace } from '../../lib/api'
import Visualizer from '../Visualizer/Visualizer'
import '../../styles/App.css'

interface AppProps {
  /** Código con el que arranca el editor. */
  initialCode?: string
}

/** Dos modos: editar el programa o recorrer la traza de su ejecución. */
export default function App({ initialCode = '' }: AppProps) {
  const [code, setCode] = useState(initialCode)
  const [trace, setTrace] = useState<Trace | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function run() {
    if (running) return
    setRunning(true)
    setError(null)
    try {
      setTrace(await fetchTrace(code))
    } catch (e) {
      setError(e instanceof BackendError ? e.message : 'Error inesperado al ejecutar el programa.')
    } finally {
      setRunning(false)
    }
  }

  if (trace) {
    return <Visualizer code={code} trace={trace} onEdit={() => setTrace(null)} />
  }

  return (
    <div className="app">
      <header className="app-header">
        <h1>Visualizador de Lua</h1>
        <button onClick={run} disabled={running}>
          {running ? 'Ejecutando…' : 'Ejecutar'}
        </button>
      </header>
      <main className="editor">
        <textarea
          aria-label="Código fuente"
          value={code}
          onChange={(e) => setCode(e.target.value)}
          spellCheck={false}
        />
        {error && <p role="alert" className="error">{error}</p>}
      </main>
    </div>
  )
}
