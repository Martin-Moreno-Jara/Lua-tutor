package lua.trace;

import static lua.trace.TraceAssert.trace;

import org.junit.jupiter.api.Test;

/** Slice 3: pila de frames, eventos call/return y valores de retorno. */
class FunctionsTest {

    private static final String FACT = "function fact(n)\n  if n <= 1 then\n    return 1\n  end\n"
            + "  return n * fact(n - 1)\nend\n\nprint(fact(3))";

    @Test
    void factDeTresLlegaACuatroFramesConNTresDosUno() {
        trace(FACT).maxStackDepthIs(4);
        // paso 9: el 'call' de fact(1)
        trace(FACT).step(9).hasEvent("call").stackIs("main", "fact[n=3]", "fact[n=2]", "fact[n=1]");
    }

    @Test
    void losReturnSalenEnOrdenInversoYRetornan1_2_6() {
        trace(FACT).returnsInOrder("1", "2", "6");
    }

    @Test
    void elEventoCallEstaEnLaLineaDeLaDefinicionConSusParametros() {
        trace(FACT).step(3).hasEvent("call").hasLine(1).inFrame("fact").localsAre("n=3")
                .frameLinesAre(8, 1);
    }

    @Test
    void elFrameQueSaleSigueEnLaPilaConReturnValuesYDesapareceDespues() {
        trace(FACT).step(12).hasEvent("return").hasLine(3).stackIs("main", "fact[n=3]", "fact[n=2]", "fact[n=1]")
                .returnsAre("1");
        trace(FACT).step(13).hasEvent("return").stackIs("main", "fact[n=3]", "fact[n=2]").returnsAre("2");
        trace(FACT).step(15).hasEvent("end").stackIs("main").frameLinesAre(8);
    }

    @Test
    void losFramesInferioresMuestranLaLineaDeSuLlamadaPendiente() {
        trace(FACT).step(11).hasLine(3).frameLinesAre(8, 5, 5, 3);
    }

    @Test
    void retornoMultipleMuestraLosDosValoresYLosRecibeLocalXY() {
        String code = "local function f()\n  local a, b = 1, 2\n  return a, b\nend\nlocal x, y = f()\nprint(x, y)";
        trace(code).returnsInOrder("1, 2");
        trace(code).step(7).hasLine(6).inFrame("main").localsAre("f=función f", "x=1", "y=2");
    }

    @Test
    void cadaFrameVeSusPropiosLocalesLosParametrosYLosDeclaradosDentro() {
        String code = "local top = 0\nlocal function f(p)\n  local q = p + 1\n  return q\nend\nf(5)";
        trace(code).step(5).hasLine(3).stackIs("main[top=0, f=función f]", "f[p=5]");
        trace(code).step(6).hasLine(4).stackIs("main[top=0, f=función f]", "f[p=5, q=6]");
    }

    @Test
    void unaFuncionSinReturnTerminaConReturnValuesVacio() {
        trace("local function f() end\nf()").step(4).hasEvent("return").returnsAre();
    }

    @Test
    void llamarANativasNoAbreFrame() {
        trace("print(1)\nlocal t = type(1)\nlocal s = tostring(t)\nprint(s)")
                .eventsAre("line", "line", "line", "line", "end").maxStackDepthIs(1);
    }

    @Test
    void elFrameTomaElNombreDeLaExpresionLlamada() {
        trace("function f() end\nf()").step(3).inFrame("f");
        trace("local t = {}\nfunction t.g() end\nt.g()").step(4).inFrame("t.g");
        trace("local h = function() end\nh()").step(3).inFrame("h");
    }

    @Test
    void sinNombreEnLaExpresionSeLlamaFuncionAnonima() {
        trace("(function() end)()").step(2).hasEvent("call").inFrame("función anónima");
        trace("local fs = { function() end }\nfs[1]()").step(3).inFrame("función anónima");
    }
}
