import type { NavAction } from '../../lib/navigation/navigation'

interface ControlsProps {
  index: number
  count: number
  canBack: boolean
  canForward: boolean
  onNavigate: (action: NavAction) => void
}

/** Botones para recorrer la traza e indicador del paso actual. */
export default function Controls({ index, count, canBack, canForward, onNavigate }: ControlsProps) {
  return (
    <div className="controls">
      <button disabled={!canBack} onClick={() => onNavigate('first')}>Primero</button>
      <button disabled={!canBack} onClick={() => onNavigate('prev')}>Anterior</button>
      <button disabled={!canForward} onClick={() => onNavigate('next')}>Siguiente</button>
      <button disabled={!canForward} onClick={() => onNavigate('last')}>Último</button>
      <span className="step-indicator">{count === 0 ? 'Sin pasos' : `Paso ${index + 1} de ${count}`}</span>
    </div>
  )
}
