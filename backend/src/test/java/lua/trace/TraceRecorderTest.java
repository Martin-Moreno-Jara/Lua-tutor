package lua.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import lua.interp.Interpreter;
import lua.interp.LuaValue;
import lua.interp.Stdlib;

import org.junit.jupiter.api.Test;

/** El recorder guarda un paso por sentencia y captura la salida del programa en su propio buffer. */
class TraceRecorderTest {

    private static TraceRecorder run(String code) {
        TraceRecorder recorder = new TraceRecorder();
        lua.interp.LuaTable globals = Stdlib.createGlobals(recorder.out());
        recorder.watchGlobals(globals);
        Interpreter.load(code, "test", globals, recorder).call(LuaValue.NONE);
        return recorder;
    }

    private static List<Integer> lines(TraceRecorder r) {
        List<Integer> out = new ArrayList<Integer>();
        for (Step s : r.steps()) out.add(s.line());
        return out;
    }

    private static List<String> stdouts(TraceRecorder r) {
        List<String> out = new ArrayList<String>();
        for (Step s : r.steps()) out.add(s.stdout());
        return out;
    }

    @Test
    void guardaUnPasoPorSentenciaConSuLineaYEventoLine() {
        TraceRecorder r = run("local a = 1\nlocal b = 2");
        assertEquals(Arrays.asList(1, 2), lines(r));
        for (Step s : r.steps()) assertEquals("line", s.event());
    }

    @Test
    void elStdoutDeCadaPasoEsLoImpresoAntesDeEseCaso() {
        TraceRecorder r = run("print(\"a\")\nprint(\"b\")\nlocal x = 1");
        assertEquals(Arrays.asList("", "a\n", "a\nb\n"), stdouts(r));
    }

    @Test
    void ioWriteTambienSeCaptura() {
        TraceRecorder r = run("io.write(\"x\")\nlocal y = 1");
        assertEquals(Arrays.asList("", "x"), stdouts(r));
    }

    @Test
    void noEscribeEnSystemOut() {
        PrintStream original = System.out;
        ByteArrayOutputStream leaked = new ByteArrayOutputStream();
        System.setOut(new PrintStream(leaked));
        try {
            run("print(\"hola\")");
        } finally {
            System.setOut(original);
        }
        assertEquals("", leaked.toString());
    }

    @Test
    void dosEjecucionesNoMezclanSuSalida() {
        TraceRecorder a = run("print(\"uno\")\nlocal x = 1");
        TraceRecorder b = run("print(\"dos\")\nlocal x = 1");
        assertEquals("uno\n", a.steps().get(1).stdout());
        assertEquals("dos\n", b.steps().get(1).stdout());
    }

    @Test
    void sinSentenciasNoHayPasos() {
        assertEquals(0, run("").steps().size());
    }

    @Test
    void finishAnadeElPasoFinalEndSinLineaConLaSalidaCompleta() {
        TraceRecorder r = run("print(\"a\")\nprint(\"b\")");
        r.finish();
        assertEquals(3, r.steps().size());
        Step end = r.steps().get(2);
        assertEquals("end", end.event());
        assertEquals(null, end.line());
        assertEquals("a\nb\n", end.stdout());
    }
}
