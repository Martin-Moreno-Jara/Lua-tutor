import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import hello from '@fixtures/hello.json'
import errorTrace from '@fixtures/error.json'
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

describe('App: errores sin pasos (sintaxis y no soportado)', () => {
  const syntaxError = {
    status: 'syntax_error',
    error: { line: 2, message: 'entrada inesperada el fin del programa' },
    steps: [],
  }

  it('un error de sintaxis se queda en el editor con un banner que dice la línea', async () => {
    mockFetch(async () => respondWith(syntaxError))
    render(<App initialCode={'local a = 1\nx = 1 +'} />)
    await run()

    const banner = await screen.findByRole('alert')
    expect(banner).toHaveTextContent('Error de sintaxis en la línea 2')
    expect(banner).toHaveTextContent('entrada inesperada el fin del programa')
    expect(editor()).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Siguiente' })).not.toBeInTheDocument()
  })

  it('la línea con el error se marca en el editor', async () => {
    mockFetch(async () => respondWith(syntaxError))
    render(<App initialCode={'local a = 1\nx = 1 +'} />)
    await run()
    expect(await screen.findByTestId('error-line')).toHaveAttribute('data-line', '2')
  })

  it('una construcción no soportada se muestra como tal', async () => {
    mockFetch(async () =>
      respondWith({ status: 'unsupported', error: { line: 1, message: 'goto no está soportado' }, steps: [] }),
    )
    render(<App initialCode="goto fin" />)
    await run()
    const banner = await screen.findByRole('alert')
    expect(banner).toHaveTextContent('Construcción no soportada en la línea 1')
    expect(banner).toHaveTextContent('goto no está soportado')
  })

  it('al editar el código se quita la marca de la línea pero se sigue viendo el mensaje', async () => {
    mockFetch(async () => respondWith(syntaxError))
    render(<App initialCode={'local a = 1\nx = 1 +'} />)
    await run()
    await screen.findByTestId('error-line')
    fireEvent.change(editor(), { target: { value: 'x = 1 + 2' } })
    expect(screen.queryByTestId('error-line')).not.toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('Error de sintaxis')
  })

  it('un error de runtime sí pasa a visualización (tiene pasos)', async () => {
    mockFetch(async () => respondWith(errorTrace))
    render(<App initialCode="x" />)
    await run()
    expect(await screen.findByText('Paso 1 de 4')).toBeInTheDocument()
  })
})

describe('App: ejemplos precargados', () => {
  const picker = () => screen.getByRole('combobox', { name: 'Ejemplos' }) as HTMLSelectElement

  it('ofrece los seis ejemplos más una opción inicial', () => {
    render(<App />)
    const options = Array.from(picker().options).map((o) => o.textContent)
    expect(options).toHaveLength(7)
    expect(options[0]).toBe('Cargar un ejemplo…')
    expect(options).toContain('Factorial recursivo')
    expect(options).toContain('Construcción no soportada (goto)')
  })

  it('elegir un ejemplo pone su código en el editor', async () => {
    render(<App initialCode="algo anterior" />)
    await userEvent.selectOptions(picker(), 'Factorial recursivo')
    expect(editor().value).toContain('function fact(n)')
    expect(editor().value).not.toContain('algo anterior')
  })

  it('el selector vuelve a la opción inicial para poder elegir el mismo ejemplo otra vez', async () => {
    render(<App />)
    await userEvent.selectOptions(picker(), 'Error de runtime')
    expect(picker().value).toBe('')
  })

  it('Ejecutar envía el código del ejemplo elegido', async () => {
    const fetchMock = mockFetch(async () => respondWith(hello))
    render(<App />)
    await userEvent.selectOptions(picker(), 'Retorno múltiple (mínimo y máximo)')
    await run()
    const [, options] = fetchMock.mock.calls[0] as unknown as [string, RequestInit]
    expect(JSON.parse(options.body as string).code).toContain('local function minmax(t)')
  })
})
