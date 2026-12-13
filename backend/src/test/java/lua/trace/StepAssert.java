package lua.trace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Aserciones sobre un paso concreto de la traza. Se obtiene con {@link TraceAssert#step(int)}. */
public final class StepAssert {

    private final TraceAssert owner;
    private final int n;
    private final Step step;

    StepAssert(TraceAssert owner, int n, Step step) {
        this.owner = owner;
        this.n = n;
        this.step = step;
    }

    /** La línea que está por ejecutarse; null para el paso final "end". */
    public StepAssert hasLine(Integer expected) {
        if (!Objects.equals(expected, step.line())) {
            throw owner.fail("paso " + n + ": línea esperada " + expected + ", obtenida " + step.line());
        }
        return this;
    }

    public StepAssert hasEvent(String expected) {
        if (!Objects.equals(expected, step.event())) {
            throw owner.fail("paso " + n + ": evento esperado " + expected + ", obtenido " + step.event());
        }
        return this;
    }

    /** La salida acumulada hasta este paso. */
    public StepAssert stdoutIs(String expected) {
        if (!Objects.equals(expected, step.stdout())) {
            throw owner.fail("paso " + n + ": stdout esperado \"" + expected.replace("\n", "\\n")
                    + "\", obtenido \"" + step.stdout().replace("\n", "\\n") + "\"");
        }
        return this;
    }

    /**
     * Las locales del frame actual (el de arriba de la pila), en orden, como "nombre=valor":
     * {@code localsAre("x=1", "s=\"hola\"")}. Ver {@link ValueText} para el formato del valor.
     */
    public StepAssert localsAre(String... expected) {
        List<String> actual = texts(currentFrame().locals());
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": locales esperadas " + Arrays.asList(expected) + ", obtenidas " + actual);
        }
        return this;
    }

    /** Las globales creadas por el programa, en orden de creación, como "nombre=valor". */
    public StepAssert globalsAre(String... expected) {
        List<String> actual = texts(step.globals());
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": globales esperadas " + Arrays.asList(expected) + ", obtenidas " + actual);
        }
        return this;
    }

    /** Nombre del frame actual. */
    public StepAssert inFrame(String expected) {
        if (!Objects.equals(expected, currentFrame().name())) {
            throw owner.fail("paso " + n + ": frame esperado " + expected + ", obtenido " + currentFrame().name());
        }
        return this;
    }

    /**
     * La pila completa, de abajo (main) hacia arriba, un texto por frame: "nombre[local=valor, ...]"
     * (sin corchetes si no tiene locales). Ej.: {@code stackIs("main", "fact[n=3]", "fact[n=2]")}.
     */
    public StepAssert stackIs(String... expected) {
        List<String> actual = new ArrayList<String>();
        for (Frame f : step.stack()) {
            List<String> ls = texts(f.locals());
            actual.add(ls.isEmpty() ? f.name() : f.name() + "[" + String.join(", ", ls) + "]");
        }
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": pila esperada " + Arrays.asList(expected) + ", obtenida " + actual);
        }
        return this;
    }

    /** La línea en la que está detenido cada frame, de abajo hacia arriba. */
    public StepAssert frameLinesAre(Integer... expected) {
        List<Integer> actual = new ArrayList<Integer>();
        for (Frame f : step.stack()) actual.add(f.line());
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": líneas de frames esperadas " + Arrays.asList(expected) + ", obtenidas " + actual);
        }
        return this;
    }

    /** Los valores que retorna el frame que sale (el de arriba), como texto. Solo en pasos "return". */
    public StepAssert returnsAre(String... expected) {
        List<Value> rv = currentFrame().returnValues();
        if (rv == null) throw owner.fail("paso " + n + ": el frame actual no tiene returnValues");
        List<String> actual = new ArrayList<String>();
        for (Value v : rv) actual.add(ValueText.of(v));
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": retorna esperado " + Arrays.asList(expected) + ", obtenido " + actual);
        }
        return this;
    }

    /** Los ids de las tablas del heap en este paso, en orden. */
    public StepAssert heapIdsAre(Integer... expected) {
        List<Integer> actual = new ArrayList<Integer>();
        for (String id : step.heap().keySet()) actual.add(Integer.valueOf(id));
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": ids del heap esperados " + Arrays.asList(expected) + ", obtenidos " + actual);
        }
        return this;
    }

    /** Las entradas de la tabla #id del heap, en orden, como "clave=valor": {@code heapTable(1, "1=10", "x=\"a\"")}. */
    public StepAssert heapTableIs(int id, String... expected) {
        Object t = step.heap().get(String.valueOf(id));
        if (t == null) throw owner.fail("paso " + n + ": no hay tabla #" + id + " en el heap");
        List<String> actual = new ArrayList<String>();
        for (HeapEntry e : ((HeapTable) t).entries()) actual.add(entryText(e));
        if (!actual.equals(Arrays.asList(expected))) {
            throw owner.fail("paso " + n + ": entradas de #" + id + " esperadas " + Arrays.asList(expected) + ", obtenidas " + actual);
        }
        return this;
    }

    /** Clave de texto de una entrada: las claves string van sin comillas, como en el código ({@code nombre=...}). */
    private static String entryText(HeapEntry e) {
        String key = "string".equals(e.key().type()) ? String.valueOf(e.key().value()) : ValueText.of(e.key());
        return key + "=" + ValueText.of(e.value());
    }

    private Frame currentFrame() {
        if (step.stack().isEmpty()) throw owner.fail("paso " + n + ": la pila está vacía");
        return step.stack().get(step.stack().size() - 1);
    }

    static List<String> texts(List<Variable> vars) {
        List<String> out = new ArrayList<String>();
        for (Variable v : vars) out.add(ValueText.of(v));
        return out;
    }
}
