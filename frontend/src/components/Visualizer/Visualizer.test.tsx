import { act, fireEvent, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import hello from '@fixtures/hello.json'
import helloCode from '@fixtures/hello.lua?raw'
import errorTrace from '@fixtures/error.json'
import errorCode from '@fixtures/error.lua?raw'
import Visualizer from './Visualizer'
import type { Trace } from '../../lib/trace'

// Fixture hello: 3 sentencias (líneas 1-3) + paso final "end" = 4 pasos.
//   1: print("hola")   2: print("mundo")   3: saludo = "listo"

function renderHello() {
  return render(<Visualizer code={helloCode} trace={hello as unknown as Trace} />)
}

const codeRegion = () => screen.getByRole('region', { name: 'Código' })
const consoleRegion = () => screen.getByRole('region', { name: 'Consola' })
const lineNumber = (li: HTMLElement) => li.querySelector('.line-number')?.textContent

/** Número de la línea resaltada, o null si no hay ninguna. */
function currentLine(): string | null {
  const marked = within(codeRegion())
    .getAllByRole('listitem')
    .filter((li) => li.getAttribute('aria-current') === 'true')
  expect(marked.length).toBeLessThanOrEqual(1)
  return marked.length === 1 ? (lineNumber(marked[0]) ?? null) : null
}

const button = (name: string) => screen.getByRole('button', { name })

describe('Visualizer', () => {
  it('tiene las tres zonas: código, estado y consola', () => {
    renderHello()
    expect(codeRegion()).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Estado' })).toBeInTheDocument()
    expect(consoleRegion()).toBeInTheDocument()
  })

  it('muestra el código con su numeración de líneas', () => {
    renderHello()
    const lines = within(codeRegion()).getAllByRole('listitem')
    expect(lines).toHaveLength(3)
    expect(lineNumber(lines[0])).toBe('1')
    expect(lines[0]).toHaveTextContent('print("hola")')
    expect(lineNumber(lines[2])).toBe('3')
    expect(lines[2]).toHaveTextContent('saludo = "listo"')
  })

  it('al empezar resalta la línea del primer paso e indica "Paso 1 de 4"', () => {
    renderHello()
    expect(currentLine()).toBe('1')
    expect(screen.getByText('Paso 1 de 4')).toBeInTheDocument()
    expect(consoleRegion()).not.toHaveTextContent('hola')
  })

  it('Siguiente cambia la línea resaltada, el contador y la consola', async () => {
    renderHello()
    await userEvent.click(button('Siguiente'))
    expect(currentLine()).toBe('2')
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
    expect(consoleRegion()).toHaveTextContent('hola')
    expect(consoleRegion()).not.toHaveTextContent('mundo')
  })

  it('Último muestra el estado final: sin línea resaltada y con toda la salida', async () => {
    renderHello()
    await userEvent.click(button('Último'))
    expect(currentLine()).toBeNull()
    expect(screen.getByText('Paso 4 de 4')).toBeInTheDocument()
    expect(consoleRegion()).toHaveTextContent('hola mundo')
  })

  it('Anterior y Primero retroceden', async () => {
    renderHello()
    await userEvent.click(button('Último'))
    await userEvent.click(button('Anterior'))
    expect(screen.getByText('Paso 3 de 4')).toBeInTheDocument()
    expect(currentLine()).toBe('3')
    await userEvent.click(button('Primero'))
    expect(screen.getByText('Paso 1 de 4')).toBeInTheDocument()
  })

  it('los botones se deshabilitan en los extremos', async () => {
    renderHello()
    expect(button('Primero')).toBeDisabled()
    expect(button('Anterior')).toBeDisabled()
    expect(button('Siguiente')).toBeEnabled()
    expect(button('Último')).toBeEnabled()

    await userEvent.click(button('Último'))
    expect(button('Siguiente')).toBeDisabled()
    expect(button('Último')).toBeDisabled()
    expect(button('Anterior')).toBeEnabled()
    expect(button('Primero')).toBeEnabled()
  })
})

describe('Visualizer con un error de runtime', () => {
  // Fixture error: 1: local t = nil   2: print("antes")   3: print(t.x)
  // Pasos: líneas 1, 2, 3 y un último paso "error" en la línea 3 (4 pasos).
  const renderError = () => render(<Visualizer code={errorCode} trace={errorTrace as unknown as Trace} />)
  const message = 'Error en la línea 3: attempt to index a nil value'
  const goLast = () => userEvent.click(button('Último'))

  it('se puede navegar normalmente por los pasos hasta el error', async () => {
    renderError()
    expect(screen.getByText('Paso 1 de 4')).toBeInTheDocument()
    await userEvent.click(button('Siguiente'))
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
  })

  it('el mensaje aparece en la consola solo en el último paso', async () => {
    renderError()
    for (let i = 0; i < 3; i++) {
      expect(consoleRegion()).not.toHaveTextContent(message)
      await userEvent.click(button('Siguiente'))
    }
    expect(consoleRegion()).toHaveTextContent(message)
  })

  it('el último paso resalta en rojo la línea del error y los anteriores no', async () => {
    renderError()
    await userEvent.click(button('Siguiente'))   // paso 2: línea 2, sin error
    const current = () =>
      within(codeRegion()).getAllByRole('listitem').find((li) => li.getAttribute('aria-current') === 'true')!
    expect(current()).toHaveAttribute('data-error', 'false')
    await goLast()
    expect(lineNumber(current())).toBe('3')
    expect(current()).toHaveAttribute('data-error', 'true')
  })

  it('con el límite de pasos también se muestra el mensaje en el último paso', async () => {
    const limit = {
      ...errorTrace,
      status: 'step_limit',
      error: { line: 3, message: 'El programa superó 1000 pasos (¿bucle infinito?)' },
    } as unknown as Trace
    render(<Visualizer code={errorCode} trace={limit} />)
    await goLast()
    expect(consoleRegion()).toHaveTextContent('El programa superó 1000 pasos')
  })
})

describe('Visualizer: reproducción', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const tick = (ms: number) => act(() => { vi.advanceTimersByTime(ms) })
  const click = (name: string) => fireEvent.click(button(name))

  it('Reproducir avanza un paso por intervalo hasta el final y vuelve a mostrar Reproducir', () => {
    renderHello()                                  // hello tiene 4 pasos
    click('Reproducir')
    expect(screen.getByRole('button', { name: 'Pausa' })).toBeInTheDocument()
    tick(600)
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
    tick(600)
    tick(600)
    expect(screen.getByText('Paso 4 de 4')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Reproducir' })).toBeInTheDocument()
  })

  it('Pausa congela el paso', () => {
    renderHello()
    click('Reproducir')
    tick(600)
    click('Pausa')
    tick(5000)
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
  })

  it('la velocidad elegida cambia el ritmo', () => {
    renderHello()
    fireEvent.change(screen.getByRole('combobox', { name: 'Velocidad' }), { target: { value: '100' } })
    click('Reproducir')
    tick(100)
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
  })

  it('el slider salta a otro paso, que se ve en el código y en la consola', () => {
    renderHello()
    fireEvent.change(screen.getByRole('slider', { name: 'Ir al paso' }), { target: { value: '3' } })
    expect(screen.getByText('Paso 3 de 4')).toBeInTheDocument()
    expect(currentLine()).toBe('3')
    expect(consoleRegion()).toHaveTextContent('hola')
  })

  it('al usar los botones a mano se pausa la reproducción', () => {
    renderHello()
    click('Reproducir')
    click('Siguiente')
    expect(screen.getByRole('button', { name: 'Reproducir' })).toBeInTheDocument()
    tick(5000)
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
  })
})
