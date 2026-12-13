import type { Value } from '../trace'

/** Texto con el que se muestra un valor de Lua en el panel de estado. */
export function formatValue(v: Value): string {
  switch (v.type) {
    case 'nil':
      return 'nil'
    case 'boolean':
      return String(v.value)
    case 'integer':
      return String(v.value)
    case 'float':
      return v.repr
    case 'string':
      return quote(v.value)
    case 'function':
      return `función ${v.name}`
    case 'table':
      return `tabla #${v.ref}`
  }
}

// Como un literal de Lua: así un salto de línea no rompe la fila y "" se distingue de nil.
function quote(s: string): string {
  const escaped = s
    .replace(/\\/g, '\\\\')
    .replace(/"/g, '\\"')
    .replace(/\n/g, '\\n')
    .replace(/\t/g, '\\t')
  return `"${escaped}"`
}
