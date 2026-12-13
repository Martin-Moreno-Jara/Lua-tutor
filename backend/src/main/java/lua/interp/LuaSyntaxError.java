package lua.interp;

/** Error al parsear un programa: dónde (línea desde 1) y qué pasó, en español. */
public class LuaSyntaxError extends RuntimeException {
    public final int line;

    public LuaSyntaxError(int line, String message) {
        super(message, null, false, false);
        this.line = line;
    }
}
