package lua.trace;

/**
 * Texto compacto de un valor de la traza, para escribir pruebas legibles:
 * {@code nil}, {@code true}, {@code 10} (entero), {@code 10.0} (flotante), {@code "hola"},
 * {@code tabla#1}, {@code función fact}.
 */
final class ValueText {
    private ValueText() {}

    static String of(Value v) {
        switch (v.type()) {
            case "nil": return "nil";
            case "boolean":
            case "integer": return String.valueOf(v.value());
            case "float": return v.repr();
            case "string": return "\"" + v.value() + "\"";
            case "table": return "tabla#" + v.ref();
            case "function": return "función " + v.name();
            default: return v.type();
        }
    }

    /** "nombre=valor". */
    static String of(Variable var) {
        return var.name() + "=" + of(var.value());
    }
}
