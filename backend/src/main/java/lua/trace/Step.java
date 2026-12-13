package lua.trace;

import java.util.List;
import java.util.Map;

/**
 * Un paso de la traza: una foto completa del estado justo antes de ejecutar {@code line}.
 * Formato JSON en docs/trace-format.md.
 *
 * @param line    línea (desde 1) que está por ejecutarse; null solo en el paso final "end"
 * @param event   "line", "call", "return", "error" o "end"
 * @param stack   frames de abajo (main) hacia arriba (el actual)
 * @param globals globales creadas o cambiadas por el programa, en orden de creación
 * @param heap    tablas alcanzables desde alguna variable visible, por id
 * @param stdout  todo lo impreso antes de este paso, acumulado
 */
public record Step(Integer line, String event, List<Frame> stack, List<Variable> globals,
                   Map<String, HeapTable> heap, String stdout) {
}
