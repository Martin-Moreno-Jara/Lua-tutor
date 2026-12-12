package lua.trace;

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
}
