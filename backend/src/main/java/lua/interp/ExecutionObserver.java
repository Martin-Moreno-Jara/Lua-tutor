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
}
