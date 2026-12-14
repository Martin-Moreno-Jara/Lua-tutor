package lua.trace;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Resultado de ejecutar un programa: lo que devuelve POST /api/trace.
 * Formato y significado de cada campo en docs/trace-format.md.
 *
 * @param status "ok", "runtime_error", "syntax_error", "unsupported" o "step_limit"
 * @param error  null cuando status es "ok"
 * @param steps  pasos de la ejecución; el último es "end" si status es "ok"
 * @param errors solo en "unsupported": todas las construcciones fuera del subconjunto, en orden
 *               (error es la primera); en los demás estados no se serializa
 */
public record Trace(String status, ErrorInfo error, List<Step> steps,
                    @JsonInclude(JsonInclude.Include.NON_NULL) List<ErrorInfo> errors) {

    public Trace(String status, ErrorInfo error, List<Step> steps) {
        this(status, error, steps, null);
    }
}
