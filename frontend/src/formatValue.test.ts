import { formatValue } from './formatValue'

describe('formatValue', () => {
  it('nil', () => {
    expect(formatValue({ type: 'nil' })).toBe('nil')
  })

  it('booleanos', () => {
    expect(formatValue({ type: 'boolean', value: true })).toBe('true')
    expect(formatValue({ type: 'boolean', value: false })).toBe('false')
  })

  it('enteros tal cual y flotantes con su repr', () => {
    expect(formatValue({ type: 'integer', value: 10 })).toBe('10')
    expect(formatValue({ type: 'integer', value: -3 })).toBe('-3')
    expect(formatValue({ type: 'float', repr: '10.0' })).toBe('10.0')
    expect(formatValue({ type: 'float', repr: 'inf' })).toBe('inf')
  })

  it('strings entre comillas', () => {
    expect(formatValue({ type: 'string', value: 'hola' })).toBe('"hola"')
    expect(formatValue({ type: 'string', value: '' })).toBe('""')
  })

  it('los saltos de línea, tabs, comillas y barras de un string se ven escapados', () => {
    expect(formatValue({ type: 'string', value: 'a\nb\tc"d\\e' })).toBe('"a\\nb\\tc\\"d\\\\e"')
  })

  it('funciones con su nombre', () => {
    expect(formatValue({ type: 'function', name: 'fact', line: 1 })).toBe('función fact')
    expect(formatValue({ type: 'function', name: 'anónima', line: 3 })).toBe('función anónima')
  })

  it('tablas como referencia a su id', () => {
    expect(formatValue({ type: 'table', ref: 1 })).toBe('tabla #1')
  })
})
