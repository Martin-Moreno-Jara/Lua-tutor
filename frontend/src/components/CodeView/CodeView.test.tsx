import { render, screen } from '@testing-library/react'
import CodeView from './CodeView'

const marked = () => screen.getAllByRole('listitem').filter((li) => li.getAttribute('aria-current') === 'true')

describe('CodeView', () => {
  it('numera las líneas desde 1 y muestra su texto', () => {
    render(<CodeView code={'local x = 1\nprint(x)'} currentLine={null} />)
    const items = screen.getAllByRole('listitem')
    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('1local x = 1')
    expect(items[1]).toHaveTextContent('2print(x)')
  })

  it('resalta solo la línea actual', () => {
    render(<CodeView code={'a\nb\nc'} currentLine={2} />)
    expect(marked()).toHaveLength(1)
    expect(marked()[0]).toHaveTextContent('2b')
  })

  it('sin línea actual (paso final) no resalta ninguna', () => {
    render(<CodeView code={'a\nb'} currentLine={null} />)
    expect(marked()).toHaveLength(0)
  })

  it('un salto de línea final no añade una línea vacía', () => {
    render(<CodeView code={'a\nb\n'} currentLine={null} />)
    expect(screen.getAllByRole('listitem')).toHaveLength(2)
  })

  it('con error, la línea actual se marca como error (en rojo)', () => {
    render(<CodeView code={'a\nb'} currentLine={2} isError />)
    const li = marked()[0]
    expect(li).toHaveTextContent('2b')
    expect(li).toHaveAttribute('data-error', 'true')
  })

  it('sin error la línea actual no lleva la marca de error', () => {
    render(<CodeView code={'a\nb'} currentLine={2} />)
    expect(marked()[0]).toHaveAttribute('data-error', 'false')
  })
})
