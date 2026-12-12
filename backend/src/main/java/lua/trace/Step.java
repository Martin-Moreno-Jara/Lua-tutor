package lua.trace;

/**
 * Un paso de la traza: una foto del estado justo antes de ejecutar {@code line}.
 * Formato JSON en docs/trace-format.md. Por ahora solo lleva línea, evento y salida;
 * pila, globales y heap se añaden en los slices 2 a 4.
 *
 * @param line   línea (desde 1) que está por ejecutarse; null solo en el paso final "end"
 * @param event  "line", "call", "return", "error" o "end"
 * @param stdout todo lo impreso antes de este paso, acumulado
 */
public record Step(Integer line, String event, String stdout) {
}
