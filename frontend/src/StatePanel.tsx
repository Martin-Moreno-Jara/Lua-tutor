import type { Step, Variable } from './trace'
import { changedVariables } from './changes'
import { formatValue } from './formatValue'

interface StatePanelProps {
  step: Step | undefined
  /** Paso anterior al actual, para resaltar lo que cambió. */
  previous: Step | undefined
}

/** Globales y frames del paso actual, con las variables que cambiaron resaltadas. */
export default function StatePanel({ step, previous }: StatePanelProps) {
  if (!step) return null
  const changed = changedVariables(previous, step)
  return (
    <div className="state">
      <VariableTable title="Globales" variables={step.globals} keyPrefix="global:" changed={changed} />
      {step.stack.map((frame, i) => (
        <VariableTable key={i} title={frame.name} variables={frame.locals} keyPrefix={`frame:${i}:`} changed={changed} />
      ))}
    </div>
  )
}

interface VariableTableProps {
  title: string
  variables: Variable[]
  keyPrefix: string
  changed: Set<string>
}

function VariableTable({ title, variables, keyPrefix, changed }: VariableTableProps) {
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
                  <span className={`value value-${v.value.type}`}>{formatValue(v.value)}</span>
                </td>
              </tr>
            )
          })
        )}
      </tbody>
    </table>
  )
}
