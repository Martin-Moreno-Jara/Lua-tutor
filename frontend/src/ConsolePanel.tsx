/** Salida del programa acumulada hasta el paso actual. */
export default function ConsolePanel({ stdout }: { stdout: string }) {
  return <pre className="console">{stdout}</pre>
}
