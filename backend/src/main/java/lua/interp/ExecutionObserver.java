package lua.interp;

/**
 * Punto de extensión del intérprete: lo avisan mientras se ejecuta el programa.
 * Lo usa el visualizador para registrar el estado paso a paso; sin observador
 * ({@link #NONE}) el intérprete se comporta exactamente igual que antes.
 */
public interface ExecutionObserver {

    /** Observador que no hace nada. */
    ExecutionObserver NONE = new ExecutionObserver() {
        @Override public void beforeStatement(int line, Scope scope) { }
    };

    /**
     * Se llama justo antes de ejecutar cada sentencia, con la línea (desde 1) donde
     * empieza y el scope en el que se ejecuta ({@link Scope#visible()} da sus locales).
     * No se llama para las sentencias vacías (';'). Los bucles avisan además antes de
     * volver a su condición o cabecera: el while antes de cada evaluación de la
     * condición, el repeat antes del until y el for en cada vuelta (con la variable ya
     * declarada) y una vez más al terminar. Si lanza una excepción, esta aborta la
     * ejecución del programa.
     */
    void beforeStatement(int line, Scope scope);

    /**
     * Pista que da el evaluador justo antes de llamar a una función del usuario: el texto de
     * la expresión llamada ("fact", "t.f", "obj:m"), o null si no es un nombre (por ejemplo
     * {@code fs[1]()}). La usa el siguiente {@link #enterFunction}.
     */
    default void callingAs(String calleeName) { }

    /**
     * Se llama al entrar a una función del usuario, con el scope nuevo de la llamada (ya con
     * los parámetros declarados) y antes de ejecutar su cuerpo. No se llama para las nativas.
     */
    default void enterFunction(LuaClosure function, Scope scope) { }

    /**
     * Se llama al salir normalmente de una función del usuario (con {@code return} o al
     * terminar su cuerpo), con los valores que retorna. Si sale por un error no se llama.
     */
    default void exitFunction(LuaValue[] returnValues) { }
}
