import { act, renderHook } from '@testing-library/react'
import { useNavigation } from './useNavigation'

// La reproducción avanza un paso cada intervalMs; con timers falsos se controla el reloj a mano.
beforeEach(() => vi.useFakeTimers())
afterEach(() => vi.useRealTimers())

const tick = (ms: number) => act(() => { vi.advanceTimersByTime(ms) })

describe('useNavigation: navegación', () => {
  it('empieza en el primer paso y no está reproduciendo', () => {
    const { result } = renderHook(() => useNavigation(5))
    expect(result.current.index).toBe(0)
    expect(result.current.playing).toBe(false)
  })

  it('go mueve el índice dentro de los límites', () => {
    const { result } = renderHook(() => useNavigation(5))
    act(() => result.current.go('last'))
    expect(result.current.index).toBe(4)
    act(() => result.current.go('next'))
    expect(result.current.index).toBe(4)
  })

  it('seek salta a cualquier paso y se queda dentro de [0, count - 1]', () => {
    const { result } = renderHook(() => useNavigation(5))
    act(() => result.current.seek(3))
    expect(result.current.index).toBe(3)
    act(() => result.current.seek(99))
    expect(result.current.index).toBe(4)
    act(() => result.current.seek(-4))
    expect(result.current.index).toBe(0)
  })
})

describe('useNavigation: reproducción', () => {
  it('avanza un paso por tick', () => {
    const { result } = renderHook(() => useNavigation(5, 600))
    act(() => result.current.play())
    expect(result.current.playing).toBe(true)
    expect(result.current.index).toBe(0)
    tick(600)
    expect(result.current.index).toBe(1)
    tick(600)
    expect(result.current.index).toBe(2)
  })

  it('no avanza antes de que pase el intervalo', () => {
    const { result } = renderHook(() => useNavigation(5, 600))
    act(() => result.current.play())
    tick(599)
    expect(result.current.index).toBe(0)
  })

  it('se detiene en el último paso y deja de reproducir', () => {
    const { result } = renderHook(() => useNavigation(3, 100))
    act(() => result.current.play())
    tick(100)
    tick(100)
    expect(result.current.index).toBe(2)
    expect(result.current.playing).toBe(false)
    tick(1000)
    expect(result.current.index).toBe(2)
  })

  it('la pausa congela el índice', () => {
    const { result } = renderHook(() => useNavigation(10, 100))
    act(() => result.current.play())
    tick(300)
    expect(result.current.index).toBe(3)
    act(() => result.current.pause())
    expect(result.current.playing).toBe(false)
    tick(2000)
    expect(result.current.index).toBe(3)
  })

  it('toggle alterna entre reproducir y pausar', () => {
    const { result } = renderHook(() => useNavigation(10, 100))
    act(() => result.current.toggle())
    expect(result.current.playing).toBe(true)
    act(() => result.current.toggle())
    expect(result.current.playing).toBe(false)
  })

  it('navegar a mano pausa la reproducción', () => {
    const { result } = renderHook(() => useNavigation(10, 100))
    act(() => result.current.play())
    tick(100)
    act(() => result.current.go('next'))
    expect(result.current.playing).toBe(false)
    const frozen = result.current.index
    tick(1000)
    expect(result.current.index).toBe(frozen)
  })

  it('saltar con seek pausa la reproducción', () => {
    const { result } = renderHook(() => useNavigation(10, 100))
    act(() => result.current.play())
    act(() => result.current.seek(6))
    expect(result.current.playing).toBe(false)
    tick(1000)
    expect(result.current.index).toBe(6)
  })

  it('reproducir desde el último paso vuelve a empezar desde el primero', () => {
    const { result } = renderHook(() => useNavigation(3, 100))
    act(() => result.current.go('last'))
    act(() => result.current.play())
    expect(result.current.index).toBe(0)
    expect(result.current.playing).toBe(true)
    tick(100)
    expect(result.current.index).toBe(1)
  })

  it('cambiar el intervalo mientras reproduce usa el nuevo ritmo', () => {
    const { result, rerender } = renderHook(({ ms }) => useNavigation(20, ms), { initialProps: { ms: 1000 } })
    act(() => result.current.play())
    tick(1000)
    expect(result.current.index).toBe(1)
    rerender({ ms: 100 })
    tick(300)
    expect(result.current.index).toBe(4)
  })

  it('con un solo paso no hay nada que reproducir', () => {
    const { result } = renderHook(() => useNavigation(1, 100))
    act(() => result.current.play())
    expect(result.current.playing).toBe(false)
  })
})
