import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import Controls from './Controls'

const props = { index: 1, count: 5, canBack: true, canForward: true }

describe('Controls', () => {
  it('muestra el paso actual contando desde 1', () => {
    render(<Controls {...props} onNavigate={() => {}} />)
    expect(screen.getByText('Paso 2 de 5')).toBeInTheDocument()
  })

  it('cada botón pide su acción de navegación', async () => {
    const onNavigate = vi.fn()
    render(<Controls {...props} onNavigate={onNavigate} />)
    for (const name of ['Primero', 'Anterior', 'Siguiente', 'Último']) {
      await userEvent.click(screen.getByRole('button', { name }))
    }
    expect(onNavigate.mock.calls.map((c) => c[0])).toEqual(['first', 'prev', 'next', 'last'])
  })

  it('en el primer paso se deshabilitan Primero y Anterior', () => {
    render(<Controls {...props} index={0} canBack={false} onNavigate={() => {}} />)
    expect(screen.getByRole('button', { name: 'Primero' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Anterior' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Siguiente' })).toBeEnabled()
  })

  it('en el último paso se deshabilitan Siguiente y Último', () => {
    render(<Controls {...props} index={4} canForward={false} onNavigate={() => {}} />)
    expect(screen.getByRole('button', { name: 'Siguiente' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Último' })).toBeDisabled()
  })

  it('sin pasos lo indica', () => {
    render(<Controls index={0} count={0} canBack={false} canForward={false} onNavigate={() => {}} />)
    expect(screen.getByText('Sin pasos')).toBeInTheDocument()
  })
})
