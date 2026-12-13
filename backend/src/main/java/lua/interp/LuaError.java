package lua.interp;

// Quién agrega la posición "archivo:línea: " al mensaje:
// - error("msg") (C) la escribe al crear el error y marca positioned.
// - Los errores de Ops (B) se crean sin posición; el evaluador (A) la agrega una sola vez.
/** Error de Lua; todo error que pcall deba poder atrapar es un LuaError. Contrato §5.3. */
public class LuaError extends RuntimeException {
    public final LuaValue value;  // string, tabla o cualquier otro valor de Lua
    public boolean positioned;    // true si el mensaje ya empieza con "archivo:línea: "

    /** Crea un error cuyo contenido es cualquier valor de Lua. */
    public LuaError(LuaValue value) {
        // Sin el registro de llamadas de Java: Lua no lo muestra y generarlo vuelve lento a pcall.
        super(value instanceof LuaString ? ((LuaString) value).value : null, null, false, false);
        this.value = value;
    }

    /**
     * Texto con caracteres fuera de ASCII (un mensaje en español) en la forma en que Lua guarda los
     * strings: un char por byte, con el texto codificado en UTF-8. Sin esto, "está" se vería "estÃ¡".
     */
    public static String asBytes(String text) {
        return new String(text.getBytes(java.nio.charset.StandardCharsets.UTF_8), java.nio.charset.StandardCharsets.ISO_8859_1);
    }

    /** Crea un error de ejecución sin posición a partir de un mensaje. */
    public LuaError(String message) {
        this(new LuaString(message));
    }
}
