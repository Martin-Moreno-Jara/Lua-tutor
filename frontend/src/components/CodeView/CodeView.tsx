interface CodeViewProps {
  code: string
  /** Línea (desde 1) que está por ejecutarse en el paso actual; null si no hay (paso final). */
  currentLine: number | null
  /** La línea actual es la que falló: se resalta en rojo. */
  isError?: boolean
}

/** El código fuente con numeración de líneas y la línea actual resaltada. */
export default function CodeView({ code, currentLine, isError = false }: CodeViewProps) {
  const lines = code.replace(/\n$/, '').split('\n')
  return (
    <ol className="code">
      {lines.map((text, i) => {
        const number = i + 1
        const current = number === currentLine
        return (
          <li
            key={number}
            className={current ? (isError ? 'code-line current error-line' : 'code-line current') : 'code-line'}
            aria-current={current}
            data-error={current && isError}
          >
            <span className="line-number">{number}</span>
            <span className="line-text">{text}</span>
          </li>
        )
      })}
    </ol>
  )
}
