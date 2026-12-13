import type { Step } from '../../lib/trace'
import ValueView from '../ValueView/ValueView'

interface HeapPanelProps {
  step: Step | undefined
  /** Tabla señalada con el mouse en alguna referencia; su tarjeta se resalta. */
  highlighted: number | null
  onHoverRef: (ref: number | null) => void
}

/** Una tarjeta por tabla del heap, con sus pares clave → valor. */
export default function HeapPanel({ step, highlighted, onHoverRef }: HeapPanelProps) {
  if (!step) return null
  const ids = Object.keys(step.heap)
  if (ids.length === 0) return <p className="empty">sin tablas</p>
  return (
    <div className="heap">
      {ids.map((id) => {
        const isHighlighted = highlighted === Number(id)
        return (
          <div
            key={id}
            role="group"
            aria-label={`Tabla #${id}`}
            className={isHighlighted ? 'card highlighted' : 'card'}
            data-highlighted={isHighlighted}
          >
            <div className="card-title">tabla #{id}</div>
            {step.heap[id].entries.length === 0 ? (
              <p className="empty">vacía</p>
            ) : (
              <table className="variables">
                <tbody>
                  {step.heap[id].entries.map((e, i) => (
                    <tr key={i}>
                      <th scope="row"><ValueView value={e.key} onHoverRef={onHoverRef} /></th>
                      <td><ValueView value={e.value} onHoverRef={onHoverRef} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        )
      })}
    </div>
  )
}
