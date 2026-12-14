import manifest from '@examples/examples.json'
import factorial from '@examples/factorial.lua?raw'
import bubbleSort from '@examples/bubble-sort.lua?raw'
import minMax from '@examples/min-max.lua?raw'
import pairs from '@examples/pairs.lua?raw'
import runtimeError from '@examples/runtime-error.lua?raw'
import unsupported from '@examples/unsupported.lua?raw'

export interface Example {
  id: string
  title: string
  /** Estado que devuelve el backend al ejecutarlo (lo comprueba una prueba del backend). */
  status: 'ok' | 'runtime_error' | 'unsupported'
  code: string
}

// El orden, los títulos y los estados salen de shared/examples/examples.json.
const CODE: Record<string, string> = {
  factorial,
  'bubble-sort': bubbleSort,
  'min-max': minMax,
  pairs,
  'runtime-error': runtimeError,
  unsupported,
}

export const EXAMPLES: Example[] = manifest.map((m) => ({
  id: m.id,
  title: m.title,
  status: m.status as Example['status'],
  code: CODE[m.id],
}))
