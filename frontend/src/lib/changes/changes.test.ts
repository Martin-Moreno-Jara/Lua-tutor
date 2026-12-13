import { changedVariables } from './changes'
import type { Frame, Step, Value, Variable } from '../trace'

const int = (n: number): Value => ({ type: 'integer', value: n })
const v = (name: string, value: Value): Variable => ({ name, value })
const frame = (name: string, locals: Variable[]): Frame => ({ name, line: 1, locals })
const step = (locals: Variable[], globals: Variable[] = [], stack?: Frame[]): Step => ({
  line: 1, event: 'line', stack: stack ?? [frame('main', locals)], globals, heap: {}, stdout: '',
})

describe('changedVariables', () => {
  it('en el primer paso no hay nada que comparar: nada cambió', () => {
    expect(changedVariables(undefined, step([v('x', int(1))])).size).toBe(0)
  })

  it('una local que cambia de valor está cambiada; una que no, no', () => {
    const changed = changedVariables(step([v('x', int(1)), v('y', int(2))]), step([v('x', int(5)), v('y', int(2))]))
    expect(changed.has('frame:0:x')).toBe(true)
    expect(changed.has('frame:0:y')).toBe(false)
  })

  it('una variable que aparece cuenta como cambiada', () => {
    expect(changedVariables(step([]), step([v('x', int(1))])).has('frame:0:x')).toBe(true)
  })

  it('pasar de entero a flotante con el mismo valor numérico es un cambio', () => {
    const changed = changedVariables(step([v('x', int(1))]), step([v('x', { type: 'float', repr: '1.0' })]))
    expect(changed.has('frame:0:x')).toBe(true)
  })

  it('las globales se comparan aparte de las locales', () => {
    const changed = changedVariables(step([v('x', int(1))]), step([v('x', int(1))], [v('x', int(9))]))
    expect(changed.has('global:x')).toBe(true)
    expect(changed.has('frame:0:x')).toBe(false)
  })

  it('un frame distinto en la misma posición tiene todas sus locales nuevas', () => {
    const prev = step([], [], [frame('main', []), frame('f', [v('n', int(1))])])
    const curr = step([], [], [frame('main', []), frame('g', [v('n', int(1))])])
    expect(changedVariables(prev, curr).has('frame:1:n')).toBe(true)
  })
})
