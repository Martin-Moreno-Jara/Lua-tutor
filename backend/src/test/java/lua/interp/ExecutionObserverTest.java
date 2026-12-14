package lua.interp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** El observador recibe la línea de cada sentencia justo antes de ejecutarla. */
class ExecutionObserverTest {

    /** Ejecuta code anotando en seen la línea de cada sentencia notificada. */
    private static void run(String code, final List<Integer> seen) {
        ExecutionObserver observer = new ExecutionObserver() {
            @Override public void beforeStatement(int line, Scope scope) { seen.add(line); }
        };
        Interpreter.load(code, "test", Stdlib.createGlobals(), observer).call(LuaValue.NONE);
    }

    private static List<Integer> lines(String code) {
        List<Integer> seen = new ArrayList<Integer>();
        run(code, seen);
        return seen;
    }

    @Test
    void notificaCadaSentenciaEnOrden() {
        assertEquals(Arrays.asList(1, 2, 3), lines("local a = 1\nlocal b = 2\na = a + b"));
    }

    @Test
    void notificaLasSentenciasDelCuerpoDeUnaFuncionAlLlamarla() {
        // la definición (1), la llamada (4) y, ya dentro de f, el return (2)
        String code = "local function f()\n  return 1\nend\nlocal r = f()";
        assertEquals(Arrays.asList(1, 4, 2), lines(code));
    }

    @Test
    void notificaLasSentenciasDeBloquesAnidados() {
        // la cabecera del for se notifica en cada vuelta y una vez más al salir (4, 5, 4, 5, 4)
        String code = "if true then\n  local x = 1\nend\nfor i = 1, 2 do\n  local y = i\nend";
        assertEquals(Arrays.asList(1, 2, 4, 5, 4, 5, 4), lines(code));
    }

    @Test
    void noNotificaLasSentenciasVacias() {
        assertEquals(Arrays.asList(1, 3), lines("local x = 1\n;\nx = 2"));
    }

    @Test
    void notificaLaSentenciaAntesDeQueFalle() {
        List<Integer> seen = new ArrayList<Integer>();
        assertThrows(LuaError.class, () -> run("local x = 1\nlocal y = nil + 1", seen));
        assertEquals(Arrays.asList(1, 2), seen);
    }

    @Test
    void sinObservadorElInterpreteSigueFuncionando() {
        LuaValue[] r = Interpreter.load("return 1 + 1", "test", Stdlib.createGlobals()).call(LuaValue.NONE);
        assertEquals("2", Ops.tostring(r[0]));
    }

    @Test
    void elObservadorRecibeElScopeConLasLocalesVisibles() {
        final List<String> names = new ArrayList<String>();
        ExecutionObserver observer = new ExecutionObserver() {
            @Override public void beforeStatement(int line, Scope scope) {
                if (line == 3) names.addAll(scope.visible().keySet());
            }
        };
        Interpreter.load("local a = 1\nlocal b = 2\nlocal c = 3", "test", Stdlib.createGlobals(), observer)
                .call(LuaValue.NONE);
        assertEquals(Arrays.asList("a", "b"), names);
    }
}
