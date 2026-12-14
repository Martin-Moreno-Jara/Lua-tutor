import { EXAMPLES } from './examples'

describe('EXAMPLES (ejemplos precargados de la demo)', () => {
  it('son los seis de la demo, en orden', () => {
    expect(EXAMPLES.map((e) => e.id)).toEqual([
      'factorial', 'bubble-sort', 'min-max', 'pairs', 'runtime-error', 'unsupported',
    ])
  })

  it('cada uno tiene título, código y el status que debe dar al ejecutarlo', () => {
    for (const e of EXAMPLES) {
      expect(e.title.length).toBeGreaterThan(0)
      expect(e.code.trim().length).toBeGreaterThan(0)
      expect(['ok', 'runtime_error', 'unsupported']).toContain(e.status)
    }
  })

  it('el código es el de shared/examples (factorial define fact y el de goto usa goto)', () => {
    expect(EXAMPLES[0].code).toContain('function fact(n)')
    expect(EXAMPLES.find((e) => e.id === 'unsupported')!.code).toContain('goto fin')
  })
})
