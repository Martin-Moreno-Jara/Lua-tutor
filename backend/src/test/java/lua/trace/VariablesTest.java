package lua.trace;

import static lua.trace.TraceAssert.trace;

import org.junit.jupiter.api.Test;

/** Slice 2: en cada paso se ven las locales del frame main y las globales del programa. */
class VariablesTest {

    // ---- valores ----

    @Test
    void unEnteroQuePasaAFlotanteSeVeDistinto() {
        String code = "local x = 1\nx = x + 0.5\nprint(x)";
        trace(code).step(1).localsAre();
        trace(code).step(2).localsAre("x=1");
        trace(code).step(3).localsAre("x=1.5");
    }

    @Test
    void diezYDiezPuntoCeroSonValoresDistintos() {
        trace("local a = 10\nlocal b = 10.0\nprint()").step(3).localsAre("a=10", "b=10.0");
    }

    @Test
    void stringsBooleanosYNil() {
        trace("local s = \"hola\"\nlocal b = false\nlocal n\nprint()")
                .step(4).localsAre("s=\"hola\"", "b=false", "n=nil");
    }

    @Test
    void lasFuncionesSeVenConSuNombre() {
        String code = "function f() end\nlocal g = f\nlocal function h() end\nlocal a = function() end\nprint()";
        trace(code).step(5).globalsAre("f=función f").localsAre("g=función f", "h=función h", "a=función anónima");
    }

    @Test
    void dosVariablesConLaMismaTablaTienenLaMismaReferencia() {
        trace("local t = {}\nlocal u = t\nlocal v = {}\nprint()")
                .step(4).localsAre("t=tabla#1", "u=tabla#1", "v=tabla#2");
    }

    // ---- locales y globales ----

    @Test
    void elPasoMuestraLoDeclaradoAntesDeEjecutarLaLinea() {
        // en el paso de "local y" todavía no existe y
        trace("local x = 1\nlocal y = 2").step(2).inFrame("main").localsAre("x=1");
    }

    @Test
    void conShadowingSeVeLaVariableMasInternaYAlSalirLaDeAfuera() {
        String code = "local x = 1\ndo\n  local x = 2\n  print(x)\nend\nprint(x)";
        trace(code).linesAre(1, 2, 3, 4, 6, null);
        trace(code).step(4).hasLine(4).localsAre("x=2");
        trace(code).step(5).hasLine(6).localsAre("x=1");
    }

    @Test
    void lasGlobalesSonSoloLasDelProgramaEnOrdenDeCreacion() {
        String code = "saludo = \"hola\"\nlocal n = 1\ncontador = n + 1\nprint()";
        trace(code).step(1).globalsAre();                 // ni print ni math ni el resto de la librería
        trace(code).step(4).globalsAre("saludo=\"hola\"", "contador=2").localsAre("n=1");
    }

    @Test
    void redefinirUnaFuncionDeLaLibreriaSeVeComoGlobal() {
        trace("print = 5\nlocal x = 1").step(2).globalsAre("print=5");
    }

    @Test
    void unaGlobalBorradaDesaparece() {
        trace("g = 1\ng = nil\nlocal x = 1").step(3).globalsAre();
    }

    @Test
    void elPasoFinalMuestraLasLocalesYGlobalesDelPrograma() {
        trace("local a = 1\nb = 2").step(3).hasEvent("end").inFrame("main").localsAre("a=1").globalsAre("b=2");
    }

    // ---- bucles ----

    @Test
    void elIndiceDelForTomaSusValoresEnLaCabeceraYDesapareceAlSalir() {
        String code = "for i = 1, 3 do\n  print(i)\nend\nlocal z = 1";
        trace(code).linesAre(1, 2, 1, 2, 1, 2, 1, 4, null);
        trace(code).localAtLine(1, "i", "1", "2", "3", "-");
        trace(code).localAtLine(2, "i", "1", "2", "3");
        trace(code).step(8).hasLine(4).localsAre();
    }

    @Test
    void unForQueNoEntraTieneSoloElPasoDeSalida() {
        trace("for i = 1, 0 do\n  print(i)\nend\nlocal z = 1").linesAre(1, 4, null);
    }

    @Test
    void unForConPasoFlotanteDaIndicesFlotantes() {
        trace("for x = 1, 2, 0.5 do\n  print(x)\nend").localAtLine(1, "x", "1.0", "1.5", "2.0", "-");
    }

    @Test
    void unBreakEnUnForNoGeneraPasoDeSalida() {
        trace("for i = 1, 3 do\n  break\nend\nlocal z = 1").linesAre(1, 2, 4, null);
    }

    @Test
    void laCondicionDelRepeatVeLasLocalesDelCuerpo() {
        String code = "local n = 0\nrepeat\n  local y = n + 1\n  n = y\nuntil y > 3";
        trace(code).localAtLine(5, "y", "1", "2", "3", "4");
        trace(code).linesAre(1, 2, 3, 4, 5, 3, 4, 5, 3, 4, 5, 3, 4, 5, null);
    }

    @Test
    void unBreakSaleDelWhileYLasLocalesDelBucleDesaparecen() {
        String code = "local i = 0\nwhile true do\n  local tmp = i\n  i = i + 1\n  if i == 2 then break end\nend\nprint(i)";
        trace(code).linesAre(1, 2, 3, 4, 5, 2, 3, 4, 5, 5, 7, null);
        trace(code).step(10).hasLine(5).localsAre("i=2", "tmp=1");
        trace(code).step(11).hasLine(7).localsAre("i=2");
    }

    @Test
    void ipairsMuestraIndiceYValorEnCadaVuelta() {
        String code = "for i, v in ipairs({10, 20}) do\n  print(i, v)\nend";
        trace(code).localAtLine(1, "i", "1", "2", "-");
        trace(code).localAtLine(2, "i", "1", "2");
        trace(code).localAtLine(2, "v", "10", "20");
    }

    @Test
    void pairsMuestraLaClaveString() {
        trace("for k, v in pairs({a = 1}) do\n  print(k)\nend").localAtLine(2, "k", "\"a\"");
    }
}
