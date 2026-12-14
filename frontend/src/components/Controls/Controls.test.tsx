import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import Controls from './Controls'

const playback = {
  playing: false,
  onTogglePlay: () => {},
  speed: 600,
  onSpeedChange: () => {},
  onSeek: () => {},
}
const props = { index: 1, count: 5, canBack: true, canForward: true, ...playback }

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
    render(<Controls {...playback} index={0} count={0} canBack={false} canForward={false} onNavigate={() => {}} />)
    expect(screen.getByText('Sin pasos')).toBeInTheDocument()
  })
})

describe('Controls: reproducción', () => {
  it('el botón dice Reproducir y, mientras reproduce, Pausa', () => {
    const { rerender } = render(<Controls {...props} onNavigate={() => {}} />)
    expect(screen.getByRole('button', { name: 'Reproducir' })).toBeInTheDocument()
    rerender(<Controls {...props} playing onNavigate={() => {}} />)
    expect(screen.getByRole('button', { name: 'Pausa' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Reproducir' })).not.toBeInTheDocument()
  })

  it('el botón pide alternar la reproducción', async () => {
    const onTogglePlay = vi.fn()
    render(<Controls {...props} onTogglePlay={onTogglePlay} onNavigate={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: 'Reproducir' }))
    expect(onTogglePlay).toHaveBeenCalledTimes(1)
  })

  it('con un solo paso no se puede reproducir', () => {
    render(<Controls {...props} count={1} index={0} canBack={false} canForward={false} onNavigate={() => {}} />)
    expect(screen.getByRole('button', { name: 'Reproducir' })).toBeDisabled()
  })

  it('el selector de velocidad muestra la actual y avisa del cambio en milisegundos', async () => {
    const onSpeedChange = vi.fn()
    render(<Controls {...props} onSpeedChange={onSpeedChange} onNavigate={() => {}} />)
    const select = screen.getByRole('combobox', { name: 'Velocidad' }) as HTMLSelectElement
    expect(select.value).toBe('600')
    await userEvent.selectOptions(select, 'Rápida')
    expect(onSpeedChange).toHaveBeenCalledWith(250)
  })

  it('el slider refleja el paso actual (desde 1) y salta al soltar en otro', () => {
    const onSeek = vi.fn()
    render(<Controls {...props} onSeek={onSeek} onNavigate={() => {}} />)
    const slider = screen.getByRole('slider', { name: 'Ir al paso' }) as HTMLInputElement
    expect(slider.min).toBe('1')
    expect(slider.max).toBe('5')
    expect(slider.value).toBe('2')
    fireEvent.change(slider, { target: { value: '4' } })
    expect(onSeek).toHaveBeenCalledWith(3)     // el slider va de 1 a N; el índice, de 0 a N - 1
  })
})
