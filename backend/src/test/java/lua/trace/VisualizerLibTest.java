package lua.trace;

import static lua.trace.TraceAssert.trace;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** El visualizador ejecuta con una tabla de globales reducida: solo la librería del subconjunto. */
class VisualizerLibTest {

    private static final String NOT_SUPPORTED = " no está soportado en el visualizador";

    // ---- lo que está fuera de la librería da un error claro en la línea de la llamada ----

    @Test
    void setmetatableNoEstaSoportadoYElErrorTieneLaLineaDeLaLlamada() {
        trace("local t = {}\nsetmetatable(t, {})")
                .hasStatus("runtime_error")
                .errorMessageIs("'setmetatable'" + NOT_SUPPORTED)
                .errorIs(2, "setmetatable");
    }

    @Test
    void lasFuncionesDeLibreriasFueraDelSubconjuntoTambienSeRechazanConSuNombreCompleto() {
        trace("coroutine.create(print)").errorMessageIs("'coroutine.create'" + NOT_SUPPORTED);
        trace("local t = {3, 1}\ntable.sort(t)").errorIs(2, "'table.sort'");
        trace("string.gsub('a', 'a', 'b')").errorMessageIs("'string.gsub'" + NOT_SUPPORTED);
        trace("io.write('x')").errorMessageIs("'io.write'" + NOT_SUPPORTED);
        trace("os.time()").errorMessageIs("'os.time'" + NOT_SUPPORTED);
        trace("math.sin(1)").errorMessageIs("'math.sin'" + NOT_SUPPORTED);
    }

    @Test
    void errorYPcallTampocoEstanSoportados() {
        trace("error('boom')").errorMessageIs("'error'" + NOT_SUPPORTED);
        trace("pcall(print)").errorMessageIs("'pcall'" + NOT_SUPPORTED);
        trace("load('x = 1')").errorMessageIs("'load'" + NOT_SUPPORTED);
        trace("local a = select('#', 1)").errorMessageIs("'select'" + NOT_SUPPORTED);
    }

    @Test
    void elErrorDeNoSoportadoDejaElPasoErrorEnLaLineaDeLaLlamada() {
        trace("print(1)\nsetmetatable({}, {})")
                .step(3).hasEvent("error").hasLine(2).stdoutIs("1\n");
    }

    @Test
    void sigueSiendoUnaFuncionAsiQueSePuedeLeerSinLlamarla() {
        trace("local f = setmetatable\nprint(type(f))").hasStatus("ok").step(3).stdoutIs("function\n");
    }

    @Test
    void lasGlobalesDelProgramaNoIncluyenNingunaFuncionDeLaLibreria() {
        trace("x = 1\nprint(x)").step(3).hasEvent("end").globalsAre("x=1");
    }

    // ---- lo permitido funciona ----

    @Test
    void laLibreriaDelSubconjuntoEstaDisponible() {
        String code = String.join("\n",
                "local t = {}",
                "table.insert(t, tonumber(\"5\"))",
                "print(type(t), tostring(t[1]), #t, math.floor(2.5), (\"ab\"):upper(), string.rep(\"x\", 2))",
                "for i, v in ipairs(t) do print(i, v) end",
                "for k, v in pairs({a = 1}) do print(k, v) end");
        trace(code).hasStatus("ok");
        assertEquals("table\t5\t1\t2\tAB\txx\n1\t5\na\t1\n", finalStdout(code));
    }

    // ---- math.random con semilla fija ----

    @Test
    void mathRandomDaLosMismosNumerosEnCadaEjecucion() {
        String code = "print(math.random(1, 100), math.random(1, 100), math.random(1, 100), math.random())";
        assertEquals(finalStdout(code), finalStdout(code));
        // y no son siempre el mismo número
        String many = "local s = {}\nfor i = 1, 20 do s[#s + 1] = math.random(1, 1000) end\nprint(s[1] == s[2] and s[2] == s[3] and s[3] == s[4])";
        assertEquals("false\n", finalStdout(many));
    }

    @Test
    void mathRandomRespetaSusRangos() {
        // pocos pasos por vuelta (el límite es 1000): se guardan el mínimo y el máximo vistos
        String ints = "local lo, hi = 100, -100\nfor i = 1, 150 do local r = math.random(-3, 3); lo = math.min(lo, r); hi = math.max(hi, r) end\nprint(lo, hi)";
        assertEquals("-3\t3\n", finalStdout(ints));
        String upTo = "local lo, hi = 100, -100\nfor i = 1, 150 do local r = math.random(6); lo = math.min(lo, r); hi = math.max(hi, r) end\nprint(lo, hi)";
        assertEquals("1\t6\n", finalStdout(upTo));
        String floats = "local lo, hi = 100, -100\nfor i = 1, 150 do local r = math.random(); lo = math.min(lo, r); hi = math.max(hi, r) end\nprint(lo >= 0, hi < 1, hi > 0.5)";
        assertEquals("true\ttrue\ttrue\n", finalStdout(floats));
    }

    @Test
    void mathRandomConUnIntervaloVacioEsUnErrorDeArgumento() {
        trace("math.random(5, 1)").hasStatus("runtime_error").errorMessageIs("bad argument #1 to 'random' (interval is empty)");
    }

    private static String finalStdout(String code) {
        Trace t = new TraceService().run(code);
        if (!"ok".equals(t.status())) throw new AssertionError(t.status() + " " + t.error());
        return t.steps().get(t.steps().size() - 1).stdout();
    }
}
