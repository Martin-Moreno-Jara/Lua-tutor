import { useEffect, useState } from 'react'
import { canGoBack, canGoForward, navigate, type NavAction } from '../navigation/navigation'

/**
 * Paso actual (índice desde 0) de una traza de `count` pasos, cómo moverse por ella y la
 * reproducción automática: avanza un paso cada `intervalMs` y se detiene sola en el último.
 * Cualquier movimiento a mano (go, seek) pausa la reproducción.
 */
export function useNavigation(count: number, intervalMs = 600) {
  const [requested, setRequested] = useState(0)
  const [playing, setPlaying] = useState(false)
  // Si la traza cambia y queda más corta, el índice se mantiene dentro de rango.
  const index = count <= 0 ? 0 : Math.min(requested, count - 1)

  // Un tick por intervalo; al cambiar el intervalo (la velocidad) el reloj se reinicia.
  useEffect(() => {
    if (!playing) return
    const id = setInterval(() => setRequested((r) => Math.min(r + 1, count - 1)), intervalMs)
    return () => clearInterval(id)
  }, [playing, intervalMs, count])

  // Al llegar al último paso la reproducción termina.
  useEffect(() => {
    if (playing && index >= count - 1) setPlaying(false)
  }, [playing, index, count])

  return {
    index,
    canBack: canGoBack(index),
    canForward: canGoForward(index, count),
    playing,
    go: (action: NavAction) => {
      setPlaying(false)
      setRequested(navigate(index, count, action))
    },
    /** Salta a un paso (índice desde 0), dentro de [0, count - 1]. */
    seek: (target: number) => {
      setPlaying(false)
      setRequested(Math.max(0, Math.min(target, count - 1)))
    },
    play: () => {
      if (count <= 1) return
      if (index >= count - 1) setRequested(0)     // desde el final, vuelve a empezar
      setPlaying(true)
    },
    pause: () => setPlaying(false),
    toggle: () => {
      if (playing) {
        setPlaying(false)
        return
      }
      if (count <= 1) return
      if (index >= count - 1) setRequested(0)
      setPlaying(true)
    },
  }
}
