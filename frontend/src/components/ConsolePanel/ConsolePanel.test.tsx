import { render } from '@testing-library/react'
import ConsolePanel from './ConsolePanel'

describe('ConsolePanel', () => {
  it('muestra la salida tal cual, con sus saltos de línea', () => {
    const { container } = render(<ConsolePanel stdout={'hola\nmundo\n'} />)
    expect(container.querySelector('pre')?.textContent).toBe('hola\nmundo\n')
  })

  it('sin salida queda vacía', () => {
    const { container } = render(<ConsolePanel stdout="" />)
    expect(container.querySelector('pre')?.textContent).toBe('')
  })
})
