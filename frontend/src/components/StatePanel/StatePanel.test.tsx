import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import fact from '@fixtures/fact.json'
import factCode from '@fixtures/fact.lua?raw'
import vars from '@fixtures/vars.json'
import varsCode from '@fixtures/vars.lua?raw'
import Visualizer from '../Visualizer/Visualizer'
import type { Trace } from '../../lib/trace'

// Fixture vars (generada por el backend):
//   1: local x = 1   2: x = x + 0.5   3: nombre = "Ana"   4: local activo = true   5: local nada
// Pasos: líneas 1, 2, 3, 4, 5 y el final (6 pasos).

function renderVars() {
  render(<Visualizer code={varsCode} trace={vars as unknown as Trace} />)
}

const state = () => screen.getByRole('region', { name: 'Estado' })
const table = (name: string) => within(state()).getByRole('table', { name })

/** La fila de la variable `name` en la tabla `tableName` ("main" o "Globales"). */
function row(tableName: string, name: string): HTMLElement {
  const header = within(table(tableName)).getByRole('rowheader', { name })
  return header.closest('tr') as HTMLElement
}

const valueOf = (tableName: string, name: string) => row(tableName, name).querySelector('td')!

async function goToStep(n: number) {
  for (let i = 1; i < n; i++) await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }))
}

describe('Panel de estado', () => {
  it('muestra las tablas de Globales y del frame main, vacías al empezar', () => {
    renderVars()
    expect(table('Globales')).toHaveTextContent('sin variables')
    expect(table('main')).toHaveTextContent('sin variables')
  })

  it('muestra cada local con su valor formateado', async () => {
    renderVars()
    await goToStep(2)
    expect(valueOf('main', 'x').textContent).toBe('1')
    await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }))   // paso 3
    expect(valueOf('main', 'x').textContent).toBe('1.5')
  })

  it('marca como cambiada la variable que cambió respecto al paso anterior', async () => {
    renderVars()
    await goToStep(3)            // x pasa de 1 a 1.5
    expect(row('main', 'x')).toHaveAttribute('data-changed', 'true')
  })

  it('una variable que no cambió deja de estar marcada', async () => {
    renderVars()
    await goToStep(4)            // x sigue en 1.5; aparece la global nombre
    expect(row('main', 'x')).toHaveAttribute('data-changed', 'false')
    expect(row('Globales', 'nombre')).toHaveAttribute('data-changed', 'true')
    expect(valueOf('Globales', 'nombre')).toHaveTextContent('"Ana"')
  })

  it('al retroceder también se compara con el paso anterior al actual', async () => {
    renderVars()
    await goToStep(4)
    await userEvent.click(screen.getByRole('button', { name: 'Anterior' }))   // paso 3
    expect(row('main', 'x')).toHaveAttribute('data-changed', 'true')
  })

  it('cada valor lleva una clase según su tipo (nil se muestra en gris)', async () => {
    renderVars()
    await userEvent.click(screen.getByRole('button', { name: 'Último' }))
    expect(valueOf('main', 'nada').querySelector('.value')).toHaveClass('value-nil')
    expect(valueOf('main', 'activo')).toHaveTextContent('true')
    expect(valueOf('main', 'activo').querySelector('.value')).toHaveClass('value-boolean')
  })
})

describe('Pila de llamadas', () => {
  const frames = () => within(state()).getAllByRole('group', { name: /^Frame / })

  it('con la fixture fact en la máxima profundidad se ven 4 frames y el de arriba tiene n = 1', async () => {
    render(<Visualizer code={factCode} trace={fact as unknown as Trace} />)
    await goToStep(11)           // línea 3 dentro de fact(1): main + fact(3), fact(2), fact(1)
    expect(frames()).toHaveLength(4)
    expect(within(frames()[0]).getByRole('rowheader', { name: 'n' }).closest('tr')).toHaveTextContent('1')
  })

  it('muestra el frame actual arriba y destacado, y main al final', async () => {
    render(<Visualizer code={factCode} trace={fact as unknown as Trace} />)
    await goToStep(11)
    const names = frames().map((f) => f.getAttribute('aria-label'))
    expect(names).toEqual(['Frame fact', 'Frame fact', 'Frame fact', 'Frame main'])
    expect(frames()[0]).toHaveAttribute('data-current', 'true')
    expect(frames()[1]).toHaveAttribute('data-current', 'false')
  })

  it('en un paso return muestra "retorna: …" solo en el frame que sale', async () => {
    render(<Visualizer code={factCode} trace={fact as unknown as Trace} />)
    await goToStep(12)           // return de fact(1) con 1
    expect(frames()[0]).toHaveTextContent('retorna: 1')
    expect(frames()[1]).not.toHaveTextContent('retorna')
    await userEvent.click(screen.getByRole('button', { name: 'Último' }))
    expect(state()).not.toHaveTextContent('retorna')
  })
})
