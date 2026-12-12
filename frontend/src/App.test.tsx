import { render, screen } from '@testing-library/react'
import hello from '@fixtures/hello.json'
import App from './App'
import type { Trace } from './trace'

describe('App', () => {
  it('muestra cuántos pasos tiene la traza de la fixture hello', () => {
    render(<App trace={hello as unknown as Trace} />)
    expect(screen.getByText('4 pasos')).toBeInTheDocument()
  })

  it('tiene las tres zonas: código, estado y consola', () => {
    render(<App trace={hello as unknown as Trace} />)
    expect(screen.getByRole('region', { name: 'Código' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Estado' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Consola' })).toBeInTheDocument()
  })
})
