import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import ValueView from './ValueView'

describe('ValueView', () => {
  it('muestra el valor formateado con una clase según su tipo', () => {
    render(<ValueView value={{ type: 'string', value: 'hola' }} />)
    expect(screen.getByText('"hola"')).toHaveClass('value', 'value-string')
  })

  it('una referencia a tabla avisa qué tabla se señala al entrar y al salir el mouse', async () => {
    const onHoverRef = vi.fn()
    render(<ValueView value={{ type: 'table', ref: 3 }} onHoverRef={onHoverRef} />)
    await userEvent.hover(screen.getByText('tabla #3'))
    expect(onHoverRef).toHaveBeenLastCalledWith(3)
    await userEvent.unhover(screen.getByText('tabla #3'))
    expect(onHoverRef).toHaveBeenLastCalledWith(null)
  })

  it('los valores que no son tablas no avisan', async () => {
    const onHoverRef = vi.fn()
    render(<ValueView value={{ type: 'integer', value: 7 }} onHoverRef={onHoverRef} />)
    await userEvent.hover(screen.getByText('7'))
    expect(onHoverRef).not.toHaveBeenCalled()
  })
})
