import type { Trace } from './trace'

/** Error con un mensaje listo para mostrarle al usuario. */
export class BackendError extends Error {}

const NO_CONNECTION = 'No se pudo conectar con el backend. ¿Está levantado?'

// Con el backend caído, el proxy de desarrollo (o un balanceador) responde 502/503/504
// en vez de fallar la conexión: para el usuario es lo mismo que no poder conectar.
const GATEWAY_ERRORS = [502, 503, 504]

/** Pide al backend la traza de un programa (POST /api/trace). */
export async function fetchTrace(code: string): Promise<Trace> {
  let response: Response
  try {
    response = await fetch('/api/trace', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ code }),
    })
  } catch {
    throw new BackendError(NO_CONNECTION)
  }
  if (GATEWAY_ERRORS.includes(response.status)) throw new BackendError(NO_CONNECTION)
  if (!response.ok) {
    throw new BackendError(`El servidor respondió con un error (${response.status}).`)
  }
  return (await response.json()) as Trace
}
