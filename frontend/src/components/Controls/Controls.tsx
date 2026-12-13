import type { NavAction } from '../../lib/navigation/navigation'

/** Velocidades de reproducción: tiempo entre pasos en milisegundos. */
export const SPEEDS = [
  { label: 'Lenta', ms: 1000 },
  { label: 'Normal', ms: 600 },
  { label: 'Rápida', ms: 250 },
  { label: 'Muy rápida', ms: 100 },
]

interface ControlsProps {
  index: number
  count: number
  canBack: boolean
  canForward: boolean
  onNavigate: (action: NavAction) => void
  playing: boolean
  onTogglePlay: () => void
  /** Milisegundos entre pasos durante la reproducción. */
  speed: number
  onSpeedChange: (ms: number) => void
  /** Salta a un paso (índice desde 0). */
  onSeek: (index: number) => void
}

/** Botones para recorrer la traza, reproducirla, elegir la velocidad y el slider de pasos. */
export default function Controls({
  index, count, canBack, canForward, onNavigate, playing, onTogglePlay, speed, onSpeedChange, onSeek,
}: ControlsProps) {
  return (
    <div className="controls">
      <button disabled={!canBack} onClick={() => onNavigate('first')}>Primero</button>
      <button disabled={!canBack} onClick={() => onNavigate('prev')}>Anterior</button>
      <button disabled={!canForward} onClick={() => onNavigate('next')}>Siguiente</button>
      <button disabled={!canForward} onClick={() => onNavigate('last')}>Último</button>
      <button className="play" disabled={count <= 1} onClick={onTogglePlay}>
        {playing ? 'Pausa' : 'Reproducir'}
      </button>
      <select aria-label="Velocidad" value={speed} onChange={(e) => onSpeedChange(Number(e.target.value))}>
        {SPEEDS.map((s) => (
          <option key={s.ms} value={s.ms}>{s.label}</option>
        ))}
      </select>
      <input
        type="range"
        aria-label="Ir al paso"
        min={1}
        max={Math.max(count, 1)}
        value={index + 1}
        disabled={count <= 1}
        onChange={(e) => onSeek(Number(e.target.value) - 1)}
      />
      <span className="step-indicator">{count === 0 ? 'Sin pasos' : `Paso ${index + 1} de ${count}`}</span>
    </div>
  )
}
