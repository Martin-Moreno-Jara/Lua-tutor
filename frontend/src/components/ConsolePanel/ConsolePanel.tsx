interface ConsolePanelProps {
  stdout: string
  /** Error que cortó el programa; solo se pasa en el paso donde ocurre. */
  error?: { line: number; message: string } | null
}

/** Salida del programa acumulada hasta el paso actual y, en el paso del error, el mensaje. */
export default function ConsolePanel({ stdout, error = null }: ConsolePanelProps) {
  return (
    <>
      <pre className="console">{stdout}</pre>
      {error && (
        <p role="alert" className="console-error">
          Error en la línea {error.line}: {error.message}
        </p>
      )}
    </>
  )
}
