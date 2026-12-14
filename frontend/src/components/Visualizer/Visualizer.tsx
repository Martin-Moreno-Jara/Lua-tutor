import { useState } from 'react'
import type { Trace } from '../../lib/trace'
import { useNavigation } from '../../lib/useNavigation/useNavigation'
import CodeView from '../CodeView/CodeView'
import Controls from '../Controls/Controls'
import ConsolePanel from '../ConsolePanel/ConsolePanel'
import StatePanel from '../StatePanel/StatePanel'
import HeapPanel from '../HeapPanel/HeapPanel'
import '../../styles/App.css'

interface VisualizerProps {
  /** Texto del programa que produjo la traza. */
  code: string
  /** Traza a mostrar (la que devolvió el backend). */
  trace: Trace
  /** Si se pasa, se muestra el botón Editar para volver al editor. */
  onEdit?: () => void
}

export default function Visualizer({ code, trace, onEdit }: VisualizerProps) {
  const [speed, setSpeed] = useState(600)
  const nav = useNavigation(trace.steps.length, speed)
  const step = trace.steps[nav.index]
  // El paso final de un runtime_error o step_limit es el único donde se muestra el error.
  const errorHere = step?.event === 'error' ? trace.error : null
  const [hoveredRef, setHoveredRef] = useState<number | null>(null)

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
          playing={nav.playing}
          onTogglePlay={nav.toggle}
          speed={speed}
          onSpeedChange={setSpeed}
          onSeek={nav.seek}
        />
        {onEdit && <button onClick={onEdit}>Editar</button>}
      </header>
      <main className="app-main">
        <section className="zone" aria-label="Código">
          <h2>Código</h2>
          <CodeView code={code} currentLine={step?.line ?? null} isError={errorHere !== null} />
        </section>
        <section className="zone" aria-label="Estado">
          <h2>Estado</h2>
          <StatePanel step={step} previous={trace.steps[nav.index - 1]} onHoverRef={setHoveredRef} />
        </section>
        <section className="zone" aria-label="Heap">
          <h2>Heap</h2>
          <HeapPanel step={step} highlighted={hoveredRef} onHoverRef={setHoveredRef} />
        </section>
        <section className="zone zone-console" aria-label="Consola">
          <h2>Consola</h2>
          <ConsolePanel stdout={step?.stdout ?? ''} error={errorHere} />
        </section>
      </main>
    </div>
  )
}
