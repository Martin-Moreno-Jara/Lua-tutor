import type { Value } from '../../lib/trace'
import { formatValue } from '../../lib/formatValue/formatValue'

interface ValueViewProps {
  value: Value
  /** Avisa qué tabla señala el mouse (null al salir). Solo lo usan los valores tabla. */
  onHoverRef?: (ref: number | null) => void
}

/** Un valor con su clase por tipo; las referencias a tablas avisan al pasar el mouse. */
export default function ValueView({ value, onHoverRef }: ValueViewProps) {
  const hover =
    value.type === 'table' && onHoverRef
      ? { onMouseEnter: () => onHoverRef(value.ref), onMouseLeave: () => onHoverRef(null) }
      : {}
  return (
    <span className={`value value-${value.type}`} {...hover}>
      {formatValue(value)}
    </span>
  )
}
