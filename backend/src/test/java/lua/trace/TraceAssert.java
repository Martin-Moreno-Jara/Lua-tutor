package lua.trace;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * DSL de aserciones sobre la traza de un programa Lua. Ejecuta el programa con
 * {@link TraceService} (sin HTTP) y permite afirmar sobre pasos concretos:
 *
 * <pre>
 *   trace("print('a')\nprint('b')")
 *       .hasStatus("ok").hasStepCount(3)
 *       .step(2).hasLine(2).stdoutIs("a\n");
 * </pre>
 *
 * Los pasos se numeran desde 1. Cuando una aserción falla, el mensaje dice qué paso, qué se
 * esperaba y qué se obtuvo, y vuelca la traza completa. Los slices siguientes añaden aquí
 * aserciones sobre pila, locales, globales y heap.
 */
public final class TraceAssert {

    private final Trace trace;

    private TraceAssert(Trace trace) {
        this.trace = trace;
    }

    /** Ejecuta code y devuelve las aserciones sobre su traza. */
    public static TraceAssert trace(String code) {
        return new TraceAssert(new TraceService().run(code));
    }

    public TraceAssert hasStatus(String expected) {
        if (!Objects.equals(expected, trace.status())) {
            throw fail("status esperado " + expected + ", obtenido " + trace.status());
        }
        return this;
    }

    /** Número de pasos de la traza (para apuntar al último). */
    public int stepCount() {
        return trace.steps().size();
    }

    /** El error de la traza: su línea y que el mensaje contenga el texto dado. */
    public TraceAssert errorIs(int line, String messageContains) {
        ErrorInfo e = trace.error();
        if (e == null) throw fail("se esperaba un error, pero la traza no tiene");
        if (e.line() != line || !e.message().contains(messageContains)) {
            throw fail("error esperado en la línea " + line + " con \"" + messageContains + "\", obtenido línea "
                    + e.line() + ": \"" + e.message() + "\"");
        }
        return this;
    }

    /** Todas las construcciones reportadas (solo "unsupported"), en orden, como "línea:texto que contiene". */
    public TraceAssert allErrorsAre(String... expected) {
        java.util.List<ErrorInfo> all = trace.errors();
        if (all == null || all.size() != expected.length) {
            throw fail("se esperaban " + expected.length + " errores, obtenidos " + all);
        }
        for (int i = 0; i < expected.length; i++) {
            int colon = expected[i].indexOf(':');
            int line = Integer.parseInt(expected[i].substring(0, colon));
            String text = expected[i].substring(colon + 1);
            if (all.get(i).line() != line || !all.get(i).message().contains(text)) {
                throw fail("error #" + (i + 1) + " esperado " + expected[i] + ", obtenido " + all.get(i));
            }
        }
        return this;
    }

    /** El mensaje de error exacto. */
    public TraceAssert errorMessageIs(String expected) {
        if (trace.error() == null || !expected.equals(trace.error().message())) {
            throw fail("mensaje esperado \"" + expected + "\", obtenido " + trace.error());
        }
        return this;
    }

    public TraceAssert hasStepCount(int expected) {
        if (trace.steps().size() != expected) {
            throw fail("se esperaban " + expected + " pasos, hay " + trace.steps().size());
        }
        return this;
    }

    /** Las líneas de todos los pasos, en orden (null para el paso final "end"). */
    public TraceAssert linesAre(Integer... expected) {
        List<Integer> actual = new java.util.ArrayList<Integer>();
        for (Step s : trace.steps()) actual.add(s.line());
        if (!actual.equals(Arrays.asList(expected))) {
            throw fail("líneas esperadas " + Arrays.asList(expected) + ", obtenidas " + actual);
        }
        return this;
    }

    /**
     * El valor de la local {@code name} en cada paso cuya línea es {@code line}, en orden;
     * "-" donde no está visible. Ej.: la cabecera de {@code for i = 1, 3} da "1", "2", "3", "-".
     */
    public TraceAssert localAtLine(int line, String name, String... expected) {
        List<String> actual = new java.util.ArrayList<String>();
        for (Step s : trace.steps()) {
            if (s.line() == null || s.line() != line) continue;
            String found = "-";
            Frame top = s.stack().get(s.stack().size() - 1);
            for (Variable v : top.locals()) if (v.name().equals(name)) found = ValueText.of(v.value());
            actual.add(found);
        }
        if (!actual.equals(Arrays.asList(expected))) {
            throw fail("'" + name + "' en la línea " + line + ": esperado " + Arrays.asList(expected)
                    + ", obtenido " + actual);
        }
        return this;
    }

    /** La mayor profundidad de pila alcanzada en toda la traza. */
    public TraceAssert maxStackDepthIs(int expected) {
        int max = 0;
        for (Step s : trace.steps()) max = Math.max(max, s.stack().size());
        if (max != expected) throw fail("profundidad máxima esperada " + expected + ", obtenida " + max);
        return this;
    }

    /** Los valores retornados en cada paso "return", en orden; los de un mismo return van separados por ", ". */
    public TraceAssert returnsInOrder(String... expected) {
        List<String> actual = new java.util.ArrayList<String>();
        for (Step s : trace.steps()) {
            if (!"return".equals(s.event())) continue;
            List<String> vs = new java.util.ArrayList<String>();
            for (Value v : s.stack().get(s.stack().size() - 1).returnValues()) vs.add(ValueText.of(v));
            actual.add(String.join(", ", vs));
        }
        if (!actual.equals(Arrays.asList(expected))) {
            throw fail("retornos esperados " + Arrays.asList(expected) + ", obtenidos " + actual);
        }
        return this;
    }

    /** Los eventos de todos los pasos, en orden. */
    public TraceAssert eventsAre(String... expected) {
        List<String> actual = new java.util.ArrayList<String>();
        for (Step s : trace.steps()) actual.add(s.event());
        if (!actual.equals(Arrays.asList(expected))) {
            throw fail("eventos esperados " + Arrays.asList(expected) + ", obtenidos " + actual);
        }
        return this;
    }

    /** Aserciones sobre el paso n (desde 1). */
    public StepAssert step(int n) {
        if (n < 1 || n > trace.steps().size()) {
            throw fail("no existe el paso " + n + "; la traza tiene " + trace.steps().size() + " pasos");
        }
        return new StepAssert(this, n, trace.steps().get(n - 1));
    }

    /** Falla con el mensaje y el volcado de la traza. */
    AssertionError fail(String message) {
        return new AssertionError(message + "\n" + dump());
    }

    private String dump() {
        StringBuilder sb = new StringBuilder("traza (status=" + trace.status() + "):\n");
        int i = 1;
        for (Step s : trace.steps()) {
            sb.append("  ").append(i++).append(") line=").append(s.line())
              .append(" event=").append(s.event())
              .append(" stdout=").append(quote(s.stdout()));
            if (!s.stack().isEmpty()) {
                sb.append(" locales=").append(StepAssert.texts(s.stack().get(s.stack().size() - 1).locals()));
            }
            sb.append(" globales=").append(StepAssert.texts(s.globals())).append('\n');
        }
        return sb.toString();
    }

    private static String quote(String s) {
        return "\"" + s.replace("\n", "\\n") + "\"";
    }
}
