package lua.trace;

/** Una variable (local o global) y su valor en un paso. */
public record Variable(String name, Value value) {
}
