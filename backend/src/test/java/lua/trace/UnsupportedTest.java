package lua.trace;

import static lua.trace.TraceAssert.trace;

import org.junit.jupiter.api.Test;

/** Una construcción fuera del subconjunto se rechaza antes de ejecutar: status "unsupported", sin pasos. */
class UnsupportedTest {

    @Test
    void gotoSeRechazaConSuLineaYSinEjecutarNada() {
        trace("print(\"no debe salir\")\ngoto fin\n::fin::")
                .hasStatus("unsupported")
                .hasStepCount(0)
                .errorIs(2, "goto no está soportado");
    }

    @Test
    void cadaConstruccionProhibidaDaUnsupportedConSuLinea() {
        trace("::a::").hasStatus("unsupported").errorIs(1, "etiquetas");
        trace("local x <const> = 1").hasStatus("unsupported").errorIs(1, "<const>");
        trace("local x = 1\nlocal y <close> = nil").hasStatus("unsupported").errorIs(2, "<close>");
        trace("local t = {...}").hasStatus("unsupported").errorIs(1, "varargs");
        trace("local t = {}\nfunction t:m() end").hasStatus("unsupported").errorIs(2, "':'");
    }

    @Test
    void reportaTodasLasConstruccionesNoSoloLaPrimera() {
        trace("goto a\nlocal x <const> = 1\n::a::")
                .hasStatus("unsupported")
                .errorIs(1, "goto")
                .allErrorsAre("1:goto", "2:<const>", "3:etiquetas");
    }

    @Test
    void unErrorDeSintaxisTienePrioridadSobreLoNoSoportado() {
        trace("goto\nx = 1 +").hasStatus("syntax_error");
    }

    @Test
    void unProgramaValidoNoSeToca() {
        trace("local s = \"a\"\nprint(s)").hasStatus("ok").hasStepCount(3);
    }
}
