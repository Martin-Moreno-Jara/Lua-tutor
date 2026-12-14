import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import tableFixture from '@fixtures/table.json'
import tableCode from '@fixtures/table.lua?raw'
import hello from '@fixtures/hello.json'
import helloCode from '@fixtures/hello.lua?raw'
import Visualizer from '../Visualizer/Visualizer'
import type { Trace } from '../../lib/trace'

// Fixture table (6 pasos):
//   1: local t = {}   2: table.insert(t, 10)   3: table.insert(t, 20)
//   4: t.nombre = "lista"   5: local alias = t   6: end
// La tabla #1 tiene [1] = 10, [2] = 20 y nombre = "lista"; t y alias la referencian.

const heap = () => screen.getByRole('region', { name: 'Heap' })
const card = (id: number) => within(heap()).getByRole('group', { name: `Tabla #${id}` })
const last = () => userEvent.click(screen.getByRole('button', { name: 'Último' }))

function renderTable() {
  render(<Visualizer code={tableCode} trace={tableFixture as unknown as Trace} />)
}

describe('Panel del heap', () => {
  it('es una zona más, sin tablas cuando el programa no las usa', () => {
    render(<Visualizer code={helloCode} trace={hello as unknown as Trace} />)
    expect(heap()).toHaveTextContent('sin tablas')
  })

  it('con la fixture table muestra la tarjeta #1 con sus entradas', async () => {
    renderTable()
    await last()
    const rows = within(card(1)).getAllByRole('row').map((r) => r.textContent)
    expect(rows).toEqual(['110', '220', '"nombre""lista"'])
  })

  it('una tabla vacía se muestra como vacía', async () => {
    renderTable()
    await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }))
    expect(card(1)).toHaveTextContent('vacía')
  })

  it('las variables que referencian la tabla muestran #1', async () => {
    renderTable()
    await last()
    const state = screen.getByRole('region', { name: 'Estado' })
    const refs = within(state).getAllByText('tabla #1')
    expect(refs).toHaveLength(2)   // t y alias
  })

  it('al pasar el mouse sobre una referencia se resalta su tarjeta', async () => {
    renderTable()
    await last()
    expect(card(1)).toHaveAttribute('data-highlighted', 'false')
    const state = screen.getByRole('region', { name: 'Estado' })
    await userEvent.hover(within(state).getAllByText('tabla #1')[0])
    expect(card(1)).toHaveAttribute('data-highlighted', 'true')
    await userEvent.unhover(within(state).getAllByText('tabla #1')[0])
    expect(card(1)).toHaveAttribute('data-highlighted', 'false')
  })
})
