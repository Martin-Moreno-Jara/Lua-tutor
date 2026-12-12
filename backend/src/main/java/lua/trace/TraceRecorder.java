package lua.trace;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lua.interp.ExecutionObserver;

/**
 * Registra la ejecución de un programa: un {@link Step} por cada sentencia, con la salida
 * acumulada hasta ese punto. Una instancia por ejecución, no se comparte entre hilos.
 *
 * <p>Uso: pasar {@link #out()} a {@code Stdlib.createGlobals} y la propia instancia como
 * observador de {@code Interpreter.load}.
 */
public final class TraceRecorder implements ExecutionObserver {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    // ISO-8859-1: un char de Java es un byte de Lua (CLAUDE.md §2). Con autoflush lo impreso
    // llega al buffer de inmediato, así que stdout está al día en cada paso.
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.ISO_8859_1);
    private final List<Step> steps = new ArrayList<Step>();

    /** Destino de print e io.write de esta ejecución. */
    public PrintStream out() {
        return out;
    }

    /** Pasos registrados hasta ahora, en orden. */
    public List<Step> steps() {
        return Collections.unmodifiableList(steps);
    }

    /** Cierra la traza con el paso final "end" (sin línea), que muestra la salida completa. */
    public void finish() {
        steps.add(new Step(null, "end", buffer.toString(StandardCharsets.ISO_8859_1)));
    }

    @Override
    public void beforeStatement(int line) {
        steps.add(new Step(line, "line", buffer.toString(StandardCharsets.ISO_8859_1)));
    }
}
