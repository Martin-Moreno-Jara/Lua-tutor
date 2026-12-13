package lua.trace;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Un valor de Lua tal como lo ve el frontend (docs/trace-format.md, "Valor"). Solo se
 * serializan los campos de su tipo: {"type":"integer","value":3}, {"type":"float","repr":"3.0"},
 * {"type":"nil"}, {"type":"table","ref":1}, {"type":"function","name":"fact","line":1}...
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Value(String type, Object value, String repr, Integer ref, String name, Integer line) {

    public static Value nil() { return new Value("nil", null, null, null, null, null); }

    public static Value bool(boolean b) { return new Value("boolean", b, null, null, null, null); }

    public static Value integer(long n) { return new Value("integer", n, null, null, null, null); }

    /** repr: el número como lo imprime Lua ("3.0", "1.5", "inf"). */
    public static Value floating(String repr) { return new Value("float", null, repr, null, null, null); }

    public static Value string(String s) { return new Value("string", s, null, null, null, null); }

    public static Value table(int ref) { return new Value("table", null, null, ref, null, null); }

    /** line: null para las funciones nativas de la librería. */
    public static Value function(String name, Integer line) { return new Value("function", null, null, null, name, line); }

    /** Tipos fuera del subconjunto (thread, userdata): solo el nombre del tipo. */
    public static Value other(String type) { return new Value(type, null, null, null, null, null); }
}
