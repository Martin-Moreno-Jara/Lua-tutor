package lua.trace;

import java.util.List;

/**
 * Una tabla del heap (docs/trace-format.md, "Heap").
 *
 * @param type    siempre "table"
 * @param entries la parte array primero y en orden, y el resto en orden de inserción
 */
public record HeapTable(String type, List<HeapEntry> entries) {

    public HeapTable(List<HeapEntry> entries) {
        this("table", entries);
    }
}
