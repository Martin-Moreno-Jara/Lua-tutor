import { fireEvent, render, screen } from '@testing-library/react'
import Editor from './Editor'

const textarea = () => screen.getByRole('textbox', { name: 'Código fuente' }) as HTMLTextAreaElement

describe('Editor', () => {
  it('muestra el código y avisa de los cambios', () => {
    const onChange = vi.fn()
    render(<Editor value="print(1)" onChange={onChange} errorLine={null} />)
    expect(textarea().value).toBe('print(1)')
    fireEvent.change(textarea(), { target: { value: 'print(2)' } })
    expect(onChange).toHaveBeenCalledWith('print(2)')
  })

  it('sin error no marca ninguna línea', () => {
    render(<Editor value={'a\nb'} onChange={() => {}} errorLine={null} />)
    expect(screen.queryByTestId('error-line')).not.toBeInTheDocument()
  })

  it('marca la línea del error', () => {
    render(<Editor value={'a\nb\nc'} onChange={() => {}} errorLine={2} />)
    expect(screen.getByTestId('error-line')).toHaveAttribute('data-line', '2')
  })
})
