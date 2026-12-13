import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import hello from '@fixtures/hello.json'
import App from './App'

// La traza de la fixture hello tiene 4 pasos; la usamos como respuesta del backend simulado.
const CODE = 'print("hola")\nprint("mundo")\nsaludo = "listo"'

/** Simula la respuesta del backend. */
function respondWith(body: unknown, init: { ok?: boolean; status?: number } = {}) {
  return { ok: init.ok ?? true, status: init.status ?? 200, json: async () => body }
}

function mockFetch(impl: () => Promise<unknown>) {
  const fetchMock = vi.fn(impl)
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

const editor = () => screen.getByRole('textbox', { name: 'Código fuente' }) as HTMLTextAreaElement
const run = () => userEvent.click(screen.getByRole('button', { name: /Ejecutar|Ejecutando/ }))

afterEach(() => vi.unstubAllGlobals())

describe('App: flujo editor → visualización', () => {
  it('empieza en el editor, con el código inicial y sin controles de pasos', () => {
    render(<App initialCode={CODE} />)
    expect(editor().value).toBe(CODE)
    expect(screen.getByRole('button', { name: 'Ejecutar' })).toBeEnabled()
    expect(screen.queryByRole('button', { name: 'Siguiente' })).not.toBeInTheDocument()
  })

  it('Ejecutar envía el código al backend por POST /api/trace', async () => {
    const fetchMock = mockFetch(async () => respondWith(hello))
    render(<App initialCode="" />)
    fireEvent.change(editor(), { target: { value: CODE } })
    await run()

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, options] = fetchMock.mock.calls[0] as unknown as [string, RequestInit]
    expect(url).toBe('/api/trace')
    expect(options.method).toBe('POST')
    expect(new Headers(options.headers).get('Content-Type')).toBe('application/json')
    expect(JSON.parse(options.body as string)).toEqual({ code: CODE })
  })

  it('con la respuesta pasa a visualización con los pasos recibidos', async () => {
    mockFetch(async () => respondWith(hello))
    render(<App initialCode={CODE} />)
    await run()

    expect(await screen.findByText('Paso 1 de 4')).toBeInTheDocument()
    expect(screen.queryByRole('textbox', { name: 'Código fuente' })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Siguiente' }))
    expect(screen.getByText('Paso 2 de 4')).toBeInTheDocument()
  })

  it('Editar vuelve al editor conservando el código', async () => {
    mockFetch(async () => respondWith(hello))
    render(<App initialCode="" />)
    fireEvent.change(editor(), { target: { value: CODE } })
    await run()
    await userEvent.click(await screen.findByRole('button', { name: 'Editar' }))

    expect(editor().value).toBe(CODE)
    expect(screen.queryByText(/Paso \d+ de/)).not.toBeInTheDocument()
  })

  it('mientras espera muestra "Ejecutando…" y no deja ejecutar dos veces', async () => {
    let resolve!: (r: unknown) => void
    const fetchMock = mockFetch(() => new Promise((r) => { resolve = r }))
    render(<App initialCode={CODE} />)
    await run()

    const busy = screen.getByRole('button', { name: 'Ejecutando…' })
    expect(busy).toBeDisabled()
    await userEvent.click(busy)
    expect(fetchMock).toHaveBeenCalledTimes(1)

    resolve(respondWith(hello))
    expect(await screen.findByText('Paso 1 de 4')).toBeInTheDocument()
  })

  it('si el backend no responde avisa, conserva el código y deja volver a intentar', async () => {
    mockFetch(async () => { throw new TypeError('Failed to fetch') })
    render(<App initialCode={CODE} />)
    await run()

    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo conectar con el backend')
    expect(editor().value).toBe(CODE)
    expect(screen.getByRole('button', { name: 'Ejecutar' })).toBeEnabled()
  })

  it('si el servidor responde con error lo indica con el código HTTP', async () => {
    mockFetch(async () => respondWith({}, { ok: false, status: 500 }))
    render(<App initialCode={CODE} />)
    await run()

    expect(await screen.findByRole('alert')).toHaveTextContent('500')
    expect(editor().value).toBe(CODE)
  })

  it.each([502, 503, 504])('un %i (el proxy no alcanza al backend) se explica como backend caído', async (status) => {
    mockFetch(async () => respondWith({}, { ok: false, status }))
    render(<App initialCode={CODE} />)
    await run()

    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo conectar con el backend')
  })

  it('un intento exitoso después de un fallo quita el aviso', async () => {
    const fetchMock = vi.fn()
      .mockRejectedValueOnce(new TypeError('Failed to fetch'))
      .mockResolvedValueOnce(respondWith(hello))
    vi.stubGlobal('fetch', fetchMock)
    render(<App initialCode={CODE} />)
    await run()
    expect(await screen.findByRole('alert')).toBeInTheDocument()
    await run()

    expect(await screen.findByText('Paso 1 de 4')).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
