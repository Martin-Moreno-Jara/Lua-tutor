package lua.trace;

import static lua.trace.TraceAssert.trace;

import org.junit.jupiter.api.Test;

/** Slice 5: errores de sintaxis, de runtime, límite de pasos y recursión infinita. */
class ErrorsTest {

    // ---- sintaxis ----

    @Test
    void unaSentenciaIncompletaEsUnErrorDeSintaxisEnLaLineaUno() {
        trace("x = 1 +").hasStatus("syntax_error").hasStepCount(0).errorIs(1, "");
    }

    @Test
    void elErrorDeSintaxisIndicaLaLineaDondeOcurre() {
        trace("local a = 1\nlocal b = 2\nlocal = 3\nprint(a)").hasStatus("syntax_error").hasStepCount(0).errorIs(3, "");
    }

    @Test
    void unBloqueSinCerrarEsUnErrorDeSintaxis() {
        trace("if true then\n  print(1)").hasStatus("syntax_error").errorIs(2, "");
    }

    @Test
    void unCaracterQueNoEsDeLuaEsUnErrorDeSintaxis() {
        trace("local x = 1\nx = 2 $ 3").hasStatus("syntax_error").errorIs(2, "$");
    }

    @Test
    void elMensajeDeSintaxisEstaEnEspanol() {
        trace("x = 1 +").errorIs(1, "se esperaba");
    }

    // ---- runtime ----

    @Test
    void unErrorDeRuntimeConservaLosPasosPrevios() {
        trace("local t = nil\nprint(t.x)")
                .hasStatus("runtime_error")
                .errorIs(2, "nil")
                .hasStepCount(3)
                .linesAre(1, 2, 2);
    }

    @Test
    void elUltimoPasoEsElErrorConElEstadoEnQueQuedoElPrograma() {
        trace("local a = 5\nprint(\"antes\")\nlocal b = nil + a")
                .hasStatus("runtime_error")
                .step(4).hasEvent("error").hasLine(3).stdoutIs("antes\n").localsAre("a=5");
    }

    @Test
    void elMensajeNoRepiteLaPosicionPorqueLaLineaVaAparte() {
        trace("local x = nil + 1").errorMessageIs("attempt to perform arithmetic on a nil value");
    }

    @Test
    void unErrorDentroDeUnaFuncionConservaLaPilaDeLlamadas() {
        String code = "local function f()\n  local x = nil + 1\nend\nf()";
        trace(code).hasStatus("runtime_error").errorIs(2, "arithmetic")
                .step(5).hasEvent("error").hasLine(2).stackIs("main[f=función f]", "f");
    }

    @Test
    void errorConUnValorQueNoEsTextoSeReportaIgual() {
        trace("error({})").hasStatus("runtime_error").errorIs(1, "table");
    }

    // ---- límite de pasos ----

    @Test
    void unBucleInfinitoSeDetieneConStepLimit() {
        trace("while true do end")
                .hasStatus("step_limit")
                .hasStepCount(1000)
                .errorIs(1, "El programa superó 1000 pasos (¿bucle infinito?)")
                .step(1000).hasEvent("error");
    }

    @Test
    void unProgramaConExactamente1000PasosTerminaBienYConUnoMasSuperaElLimite() {
        // n sentencias = n pasos de línea + el paso end
        trace("x = 1\n".repeat(999)).hasStatus("ok").hasStepCount(1000);
        trace("x = 1\n".repeat(1000)).hasStatus("step_limit").hasStepCount(1000);
    }

    @Test
    void elStepLimitTambienCortaUnaRecursionLarga() {
        trace("local function f(n)\n  if n == 0 then return 0 end\n  return f(n - 1)\nend\nf(150)\nf(150)")
                .hasStatus("step_limit").hasStepCount(1000);
    }

    // ---- recursión infinita ----

    @Test
    void unaRecursionInfinitaEsUnErrorDeRuntimeNoUnaCaida() {
        trace("function f() return f() end\nf()")
                .hasStatus("runtime_error")
                .errorIs(1, "stack overflow")
                .step(trace("function f() return f() end\nf()").stepCount()).hasEvent("error");
    }

    @Test
    void despuesDeUnDesbordamientoElServidorSigueEjecutando() {
        trace("function f() return f() end\nf()").hasStatus("runtime_error");
        trace("print(1)").hasStatus("ok").hasStepCount(2);
    }
}
