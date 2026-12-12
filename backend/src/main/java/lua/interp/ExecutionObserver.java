package lua.interp;

/**
 * Punto de extensión del intérprete: lo avisan mientras se ejecuta el programa.
 * Lo usa el visualizador para registrar el estado paso a paso; sin observador
 * ({@link #NONE}) el intérprete se comporta exactamente igual que antes.
 */
public interface ExecutionObserver {

    /** Observador que no hace nada. */
    ExecutionObserver NONE = new ExecutionObserver() {
        @Override public void beforeStatement(int line) { }
    };

    /**
     * Se llama justo antes de ejecutar cada sentencia, con la línea (desde 1) donde
     * empieza. No se llama para las sentencias vacías (';'). Si lanza una excepción,
     * esta aborta la ejecución del programa.
     */
    void beforeStatement(int line);
}
