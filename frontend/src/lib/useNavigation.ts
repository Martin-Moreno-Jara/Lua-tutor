import { useState } from 'react'
import { canGoBack, canGoForward, navigate, type NavAction } from './navigation/navigation'

/** Paso actual (índice desde 0) de una traza de `count` pasos y cómo moverse por ella. */
export function useNavigation(count: number) {
  const [requested, setRequested] = useState(0)
  // Si la traza cambia y queda más corta, el índice se mantiene dentro de rango.
  const index = count <= 0 ? 0 : Math.min(requested, count - 1)
  return {
    index,
    canBack: canGoBack(index),
    canForward: canGoForward(index, count),
    go: (action: NavAction) => setRequested(navigate(index, count, action)),
  }
}
