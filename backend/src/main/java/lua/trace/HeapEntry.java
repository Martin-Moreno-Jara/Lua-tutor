package lua.trace;

/** Un par clave → valor de una tabla del heap. */
public record HeapEntry(Value key, Value value) {
}
