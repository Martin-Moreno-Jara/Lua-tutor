import type { Trace } from './trace'
import { useNavigation } from './useNavigation'
import CodeView from './CodeView'
import Controls from './Controls'
import ConsolePanel from './ConsolePanel'
import './App.css'

interface AppProps {
  /** Texto del programa que produjo la traza. */
  code: string
  /** Traza a mostrar. Por ahora viene de una fixture; desde la tarea 1.3, del backend. */
  trace: Trace
}

export default function App({ code, trace }: AppProps) {
  const nav = useNavigation(trace.steps.length)
  const step = trace.steps[nav.index]

  return (
    <div className="app">
      <header className="app-header">
        <h1>Visualizador de Lua</h1>
        <Controls
          index={nav.index}
          count={trace.steps.length}
          canBack={nav.canBack}
          canForward={nav.canForward}
          onNavigate={nav.go}
        />
      </header>
      <main className="app-main">
        <section className="zone" aria-label="Código">
          <h2>Código</h2>
          <CodeView code={code} currentLine={step?.line ?? null} />
        </section>
        <section className="zone" aria-label="Estado">
          <h2>Estado</h2>
        </section>
        <section className="zone zone-console" aria-label="Consola">
          <h2>Consola</h2>
          <ConsolePanel stdout={step?.stdout ?? ''} />
        </section>
      </main>
    </div>
  )
}
