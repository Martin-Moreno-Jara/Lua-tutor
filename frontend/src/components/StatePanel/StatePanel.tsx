import type { Step, Variable } from '../../lib/trace'
import { changedVariables } from '../../lib/changes/changes'
import { formatValue } from '../../lib/formatValue/formatValue'
import ValueView from '../ValueView/ValueView'

interface StatePanelProps {
  step: Step | undefined
  /** Paso anterior al actual, para resaltar lo que cambió. */
  previous: Step | undefined
  /** Avisa qué tabla señala el mouse, para resaltar su tarjeta en el heap. */
  onHoverRef?: (ref: number | null) => void
}

/** Globales y pila de frames del paso actual (el actual arriba), con las variables que cambiaron resaltadas. */
export default function StatePanel({ step, previous, onHoverRef }: StatePanelProps) {
  if (!step) return null
  const changed = changedVariables(previous, step)
  return (
    <div className="state">
      <VariableTable title="Globales" variables={step.globals} keyPrefix="global:" changed={changed} onHoverRef={onHoverRef} />
      {/* La pila se dibuja con el frame actual arriba y main al final. */}
      {step.stack.map((frame, i) => ({ frame, i })).reverse().map(({ frame, i }) => {
        const current = i === step.stack.length - 1
        return (
          <div
            key={i}
            role="group"
            aria-label={`Frame ${frame.name}`}
            className={current ? 'frame current' : 'frame'}
            data-current={current}
          >
            <VariableTable title={frame.name} variables={frame.locals} keyPrefix={`frame:${i}:`} changed={changed} onHoverRef={onHoverRef} />
            {frame.returnValues && (
              <p className="returns">
                retorna: {frame.returnValues.length === 0 ? '(nada)' : frame.returnValues.map(formatValue).join(', ')}
              </p>
            )}
          </div>
        )
      })}
    </div>
  )
}

interface VariableTableProps {
  title: string
  variables: Variable[]
  keyPrefix: string
  changed: Set<string>
  onHoverRef?: (ref: number | null) => void
}

function VariableTable({ title, variables, keyPrefix, changed, onHoverRef }: VariableTableProps) {
  return (
    <table className="variables" aria-label={title}>
      <caption>{title}</caption>
      <tbody>
        {variables.length === 0 ? (
          <tr>
            <td className="empty" colSpan={2}>sin variables</td>
          </tr>
        ) : (
          variables.map((v) => {
            const isChanged = changed.has(keyPrefix + v.name)
            return (
              <tr key={v.name} className={isChanged ? 'changed' : undefined} data-changed={isChanged}>
                <th scope="row">{v.name}</th>
                <td>
                  <ValueView value={v.value} onHoverRef={onHoverRef} />
                </td>
              </tr>
            )
          })
        )}
      </tbody>
    </table>
  )
}
