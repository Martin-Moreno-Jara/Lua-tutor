import { useState } from 'react'

interface EditorProps {
  value: string
  onChange: (value: string) => void
  /** Línea (desde 1) que se marca en rojo; null si no hay ninguna. */
  errorLine: number | null
}

// Deben coincidir con .editor-area en App.css: la banda se coloca por cálculo, no por medición.
const LINE_HEIGHT_REM = 1.4
const PADDING_REM = 0.5

/** Área de texto para el código, con una banda detrás que marca la línea del error. */
export default function Editor({ value, onChange, errorLine }: EditorProps) {
  const [scrollTop, setScrollTop] = useState(0)
  const rem = typeof window === 'undefined' ? 16 : parseFloat(getComputedStyle(document.documentElement).fontSize) || 16
  return (
    <div className="editor-box">
      {errorLine !== null && (
        <div
          data-testid="error-line"
          data-line={errorLine}
          className="error-band"
          style={{
            top: (PADDING_REM + (errorLine - 1) * LINE_HEIGHT_REM) * rem - scrollTop,
            height: LINE_HEIGHT_REM * rem,
          }}
        />
      )}
      <textarea
        className="editor-area"
        aria-label="Código fuente"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onScroll={(e) => setScrollTop(e.currentTarget.scrollTop)}
        spellCheck={false}
        wrap="off"
      />
    </div>
  )
}
