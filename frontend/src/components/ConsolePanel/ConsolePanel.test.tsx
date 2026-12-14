import { render, screen } from '@testing-library/react'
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

  it('con error muestra el mensaje con su línea después de la salida', () => {
    render(<ConsolePanel stdout={'antes\n'} error={{ line: 3, message: 'attempt to index a nil value' }} />)
    expect(screen.getByRole('alert')).toHaveTextContent('Error en la línea 3: attempt to index a nil value')
  })

  it('sin error no hay alerta', () => {
    render(<ConsolePanel stdout="x" />)
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
