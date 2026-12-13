import { canGoBack, canGoForward, navigate } from './navigation'

// navigate(index, count, acción) -> nuevo índice. count es el número de pasos de la traza.
describe('navigate', () => {
  it('siguiente avanza un paso', () => {
    expect(navigate(0, 4, 'next')).toBe(1)
  })

  it('siguiente no pasa del último paso', () => {
    expect(navigate(3, 4, 'next')).toBe(3)
  })

  it('anterior retrocede un paso', () => {
    expect(navigate(2, 4, 'prev')).toBe(1)
  })

  it('anterior no baja del primer paso', () => {
    expect(navigate(0, 4, 'prev')).toBe(0)
  })

  it('primero lleva al paso 0 y último al final', () => {
    expect(navigate(2, 4, 'first')).toBe(0)
    expect(navigate(1, 4, 'last')).toBe(3)
  })

  it('con una traza vacía el índice se queda en 0', () => {
    for (const action of ['first', 'prev', 'next', 'last'] as const) {
      expect(navigate(0, 0, action)).toBe(0)
    }
  })
})

describe('canGoBack / canGoForward', () => {
  it('no se puede retroceder en el primer paso ni avanzar en el último', () => {
    expect(canGoBack(0)).toBe(false)
    expect(canGoBack(1)).toBe(true)
    expect(canGoForward(3, 4)).toBe(false)
    expect(canGoForward(2, 4)).toBe(true)
    expect(canGoForward(0, 0)).toBe(false)
  })
})
