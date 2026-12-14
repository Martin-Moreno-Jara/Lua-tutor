package lua.trace;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Un frame de la pila de llamadas (docs/trace-format.md, "Frame").
 *
 * @param name         "main" para el programa principal
 * @param line         línea en la que está detenido el frame
 * @param locals       locales visibles, en orden de declaración
 * @param returnValues solo en el frame que sale en un paso "return"; si no, no se serializa
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Frame(String name, int line, List<Variable> locals, List<Value> returnValues) {

    public Frame(String name, int line, List<Variable> locals) {
        this(name, line, locals, null);
    }
}
