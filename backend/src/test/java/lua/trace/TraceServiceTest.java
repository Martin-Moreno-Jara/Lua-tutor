package lua.trace;

import static lua.trace.TraceAssert.trace;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import lua.interp.LuaError;

import org.junit.jupiter.api.Test;

/** Comportamiento de la traza del slice 1: un paso por sentencia, condiciones de while y paso final. */
class TraceServiceTest {

    @Test
    void dosPrintDanTresPasosLosDosDeLineaMasElFinal() {
        trace("print(\"a\")\nprint(\"b\")")
                .hasStatus("ok")
                .hasStepCount(3)
                .step(1).hasLine(1).hasEvent("line").stdoutIs("");
        trace("print(\"a\")\nprint(\"b\")")
                .step(2).hasLine(2).stdoutIs("a\n");
        trace("print(\"a\")\nprint(\"b\")")
                .step(3).hasEvent("end").hasLine(null).stdoutIs("a\nb\n");
    }

    @Test
    void unWhileGeneraUnPasoParaLaCondicionEnCadaVuelta() {
        // la condición (línea 2) se evalúa 4 veces: 3 verdaderas y la última falsa
        String code = "local i = 0\nwhile i < 3 do\n  i = i + 1\nend";
        trace(code).linesAre(1, 2, 3, 2, 3, 2, 3, 2, null);
    }

    @Test
    void unWhileQueNuncaEntraTienePasoDeCondicionYSigue() {
        trace("while false do\n  local x = 1\nend\nlocal y = 2")
                .linesAre(1, 4, null);
    }

    @Test
    void unBreakSaleDelWhileSinReevaluarLaCondicion() {
        String code = "while true do\n  break\nend\nlocal y = 1";
        trace(code).linesAre(1, 2, 4, null);
    }

    @Test
    void unErrorEnLaCondicionDeUnaVueltaPosteriorSeAtribuyeALaLineaDelWhile() {
        // i pasa a ser nil en la vuelta 1: la comparación nil < 3 falla en la línea 2, no en la 3
        String code = "local i = 0\nwhile i < 3 do\n  i = nil\nend";
        LuaError e = assertThrows(LuaError.class, () -> new TraceService().run(code));
        assertTrue(e.value.toString().contains("main:2:"), e.value.toString());
    }

    @Test
    void dosEjecucionesSeguidasNoMezclanSalidaNiPasos() {
        trace("print(\"uno\")").step(2).hasEvent("end").stdoutIs("uno\n");
        trace("print(\"dos\")").step(2).hasEvent("end").stdoutIs("dos\n");
    }
}
