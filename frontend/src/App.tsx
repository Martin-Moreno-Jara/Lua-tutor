import type { Trace } from './trace'
import './App.css'

interface AppProps {
  /** Traza a mostrar. Por ahora viene de una fixture; desde la tarea 1.3, del backend. */
  trace: Trace
}

export default function App({ trace }: AppProps) {
  return (
    <div className="app">
      <header className="app-header">
        <h1>Visualizador de Lua</h1>
        <p className="step-count">{trace.steps.length} pasos</p>
      </header>
      <main className="app-main">
        <section className="zone" aria-label="Código">
          <h2>Código</h2>
        </section>
        <section className="zone" aria-label="Estado">
          <h2>Estado</h2>
        </section>
        <section className="zone zone-console" aria-label="Consola">
          <h2>Consola</h2>
        </section>
      </main>
    </div>
  )
}
