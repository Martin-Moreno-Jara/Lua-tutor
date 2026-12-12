// Lógica de navegación por los pasos de la traza, sin nada de interfaz.
// El índice va de 0 a count - 1 (el "paso 1" que ve el usuario es el índice 0).

export type NavAction = 'first' | 'prev' | 'next' | 'last'

/** Índice resultante de aplicar la acción; siempre queda dentro de [0, count - 1]. */
export function navigate(index: number, count: number, action: NavAction): number {
  if (count <= 0) return 0
  const last = count - 1
  switch (action) {
    case 'first':
      return 0
    case 'prev':
      return Math.max(0, Math.min(index, last) - 1)
    case 'next':
      return Math.min(last, index + 1)
    case 'last':
      return last
  }
}

export const canGoBack = (index: number): boolean => index > 0

export const canGoForward = (index: number, count: number): boolean => index < count - 1
