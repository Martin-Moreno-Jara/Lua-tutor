package lua.trace;

import static lua.trace.TraceAssert.trace;

import org.junit.jupiter.api.Test;

/** Slice 4: las tablas alcanzables desde variables visibles van al heap, con id estable. */
class HeapTest {

    @Test
    void dosVariablesConLaMismaTablaComparteRefYElHeapTieneUnaSola() {
        trace("local a = {}\nlocal b = a\nprint()")
                .step(3).localsAre("a=tabla#1", "b=tabla#1").heapIdsAre(1).heapTableIs(1);
    }

    @Test
    void elHeapMuestraLasEntradasDeLaTablaYSeActualiza() {
        String code = "local a = {}\na[1] = 5\nprint()";
        trace(code).step(2).heapTableIs(1);
        trace(code).step(3).heapTableIs(1, "1=5");
    }

    @Test
    void laParteArrayVaPrimeroYEnOrdenYElRestoEnOrdenDeInsercion() {
        trace("local t = {}\nt.b = 1\nt[2] = 20\nt.a = 2\nt[1] = 10\nprint()")
                .step(6).heapTableIs(1, "1=10", "2=20", "b=1", "a=2");
    }

    @Test
    void unaTablaQueSeContieneASiMismaNoRompeLaSerializacion() {
        trace("local t = {}\nt.self = t\nprint()").step(3).heapIdsAre(1).heapTableIs(1, "self=tabla#1");
    }

    @Test
    void dosTablasQueSeReferencianEnCirculo() {
        trace("local a = {}\nlocal b = {a}\na.b = b\nprint()")
                .step(4).heapIdsAre(1, 2).heapTableIs(1, "b=tabla#2").heapTableIs(2, "1=tabla#1");
    }

    @Test
    void unaTablaAnidadaProduceTresObjetosEnElHeap() {
        trace("local t = { {1}, {2} }\nprint()")
                .step(2).heapIdsAre(1, 2, 3)
                .heapTableIs(1, "1=tabla#2", "2=tabla#3").heapTableIs(2, "1=1").heapTableIs(3, "1=2");
    }

    @Test
    void unaTablaQueYaNoEsAlcanzableDesapareceYSuIdNoSeReutiliza() {
        String code = "local t = {}\nt = nil\nlocal u = {}\nprint()";
        trace(code).step(2).heapIdsAre(1);
        trace(code).step(3).heapIdsAre();
        trace(code).step(4).localsAre("t=nil", "u=tabla#2").heapIdsAre(2);
    }

    @Test
    void lasTablasEnGlobalesTambienEstanEnElHeap() {
        trace("g = {1}\nprint()").step(2).globalsAre("g=tabla#1").heapIdsAre(1).heapTableIs(1, "1=1");
    }

    @Test
    void unaTablaDeUnFrameInferiorSigueEnElHeapMientrasEsaLlamadaEstaPendiente() {
        String code = "local function f()\n  return 1\nend\nlocal function g()\n  local t = {}\n  return f()\nend\ng()";
        // dentro de f: la t de g (frame de abajo) sigue visible
        trace(code).step(8).hasLine(2).stackIs("main[f=función f, g=función g]", "g[t=tabla#1]", "f").heapIdsAre(1);
    }

    @Test
    void laTablaQueRetornaUnaFuncionEstaEnElHeapEnElPasoReturn() {
        String code = "local function f()\n  return {7}\nend\nlocal r = f()\nprint(r)";
        trace(code).step(5).hasEvent("return").returnsAre("tabla#1").heapIdsAre(1).heapTableIs(1, "1=7");
    }

    @Test
    void lasLocalesDeUnFrameQueSaleYaNoMantienenSuTabla() {
        String code = "local function f()\n  local t = {}\nend\nf()\nprint()";
        trace(code).step(5).hasEvent("return").heapIdsAre(1);
        trace(code).step(6).heapIdsAre();
    }
}
