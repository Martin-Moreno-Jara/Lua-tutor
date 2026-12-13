import { useState } from 'react'
import type { Trace } from '../../lib/trace'
import { BackendError, fetchTrace } from '../../lib/api'
import Visualizer from '../Visualizer/Visualizer'
import Editor from '../Editor/Editor'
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
  // Error de sintaxis o construcción no soportada: no hay pasos, así que se queda en el editor.
  const [problem, setProblem] = useState<{ title: string; line: number; message: string } | null>(null)
  const [markedLine, setMarkedLine] = useState<number | null>(null)

  async function run() {
    if (running) return
    setRunning(true)
    setError(null)
    setProblem(null)
    setMarkedLine(null)
    try {
      const result = await fetchTrace(code)
      if (result.steps.length === 0 && result.error) {
        const title = result.status === 'unsupported' ? 'Construcción no soportada' : 'Error de sintaxis'
        setProblem({ title, line: result.error.line, message: result.error.message })
        setMarkedLine(result.error.line)
      } else {
        setTrace(result)
      }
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
        <Editor
          value={code}
          onChange={(value) => {
            setCode(value)
            setMarkedLine(null)   // al editar, la línea marcada ya no es confiable
          }}
          errorLine={markedLine}
        />
        {problem && (
          <p role="alert" className="error">
            {problem.title} en la línea {problem.line}: {problem.message}
          </p>
        )}
        {error && <p role="alert" className="error">{error}</p>}
      </main>
    </div>
  )
}
