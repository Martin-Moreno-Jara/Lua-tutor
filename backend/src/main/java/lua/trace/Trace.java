package lua.trace;

import java.util.List;

/**
 * Resultado de ejecutar un programa: lo que devuelve POST /api/trace.
 * Formato y significado de cada campo en docs/trace-format.md.
 *
 * @param status "ok", "runtime_error", "syntax_error", "unsupported" o "step_limit"
 * @param error  null cuando status es "ok"
 * @param steps  pasos de la ejecución; el último es "end" si status es "ok"
 */
public record Trace(String status, ErrorInfo error, List<Step> steps) {
}
