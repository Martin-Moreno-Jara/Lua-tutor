package lua.trace;

/** Error que cortó la ejecución (o impidió empezarla). Solo se usa cuando status != "ok". */
public record ErrorInfo(int line, String message) {
}
