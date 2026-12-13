// Tipos del contrato de la traza. Fuente de verdad: docs/trace-format.md.

export type Value =
  | { type: 'nil' }
  | { type: 'boolean'; value: boolean }
  | { type: 'integer'; value: number }
  | { type: 'float'; repr: string }
  | { type: 'string'; value: string }
  | { type: 'table'; ref: number }
  | { type: 'function'; name: string; line?: number }   // sin line: función de la librería ('nativa')

export interface Variable {
  name: string
  value: Value
}

export interface Frame {
  name: string
  line: number
  locals: Variable[]
  returnValues?: Value[]
}

export interface HeapTable {
  type: 'table'
  entries: { key: Value; value: Value }[]
}

export type StepEvent = 'line' | 'call' | 'return' | 'error' | 'end'

export interface Step {
  line: number | null
  event: StepEvent
  stack: Frame[]
  globals: Variable[]
  heap: Record<string, HeapTable>
  stdout: string
}

export type TraceStatus = 'ok' | 'runtime_error' | 'syntax_error' | 'unsupported' | 'step_limit'

export interface Trace {
  status: TraceStatus
  error: { line: number; message: string } | null
  steps: Step[]
}
