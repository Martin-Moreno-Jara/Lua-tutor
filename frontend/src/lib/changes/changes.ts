import type { Step, Variable } from '../trace'

/**
 * Claves de las variables que cambiaron respecto al paso anterior: "global:<nombre>" y
 * "frame:<posición en la pila>:<nombre>". Una variable nueva cuenta como cambiada. En el
 * primer paso (sin anterior) no hay cambios.
 */
export function changedVariables(previous: Step | undefined, current: Step): Set<string> {
  const changed = new Set<string>()
  if (!previous) return changed

  compare(previous.globals, current.globals, 'global:', changed)
  current.stack.forEach((frame, i) => {
    const before = previous.stack[i]
    // Si en esa posición hay otro frame (otra llamada), todo lo suyo es nuevo.
    const beforeLocals = before && before.name === frame.name ? before.locals : []
    compare(beforeLocals, frame.locals, `frame:${i}:`, changed)
  })
  return changed
}

function compare(before: Variable[], now: Variable[], prefix: string, out: Set<string>) {
  const old = new Map(before.map((v) => [v.name, JSON.stringify(v.value)]))
  for (const v of now) {
    if (old.get(v.name) !== JSON.stringify(v.value)) out.add(prefix + v.name)
  }
}
