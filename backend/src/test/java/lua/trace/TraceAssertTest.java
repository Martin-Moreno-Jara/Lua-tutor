package lua.trace;

import static lua.trace.TraceAssert.trace;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Pruebas del DSL de aserciones de traza (TraceAssert): pasa cuando debe y explica bien cuando falla. */
class TraceAssertTest {

    private static final String PROGRAMA = "print(\"a\")\nprint(\"b\")";

    @Test
    void lasAsercionesCorrectasEncadenanSinFallar() {
        trace(PROGRAMA)
                .hasStatus("ok")
                .hasStepCount(3)
                .linesAre(1, 2, null)
                .step(2).hasLine(2).hasEvent("line").stdoutIs("a\n");
    }

    @Test
    void elUltimoPasoSeNumeraComoCualquierOtro() {
        trace(PROGRAMA).step(3).hasEvent("end").hasLine(null).stdoutIs("a\nb\n");
    }

    @Test
    void unaLineaIncorrectaDiceQuePasoYQueSeEsperabaYQueSeObtuvo() {
        AssertionError e = assertThrows(AssertionError.class, () -> trace(PROGRAMA).step(2).hasLine(5));
        String m = e.getMessage();
        assertTrue(m.contains("paso 2"), m);
        assertTrue(m.contains("línea"), m);
        assertTrue(m.contains("5") && m.contains("2"), m);
    }

    @Test
    void unStdoutIncorrectoFalla() {
        assertThrows(AssertionError.class, () -> trace(PROGRAMA).step(2).stdoutIs("otra cosa"));
    }

    @Test
    void unNumeroDePasosIncorrectoMuestraLaTraza() {
        AssertionError e = assertThrows(AssertionError.class, () -> trace(PROGRAMA).hasStepCount(9));
        assertTrue(e.getMessage().contains("line"), e.getMessage());   // incluye el volcado de la traza
    }

    @Test
    void unPasoQueNoExisteFalla() {
        AssertionError e = assertThrows(AssertionError.class, () -> trace(PROGRAMA).step(9));
        assertTrue(e.getMessage().contains("no existe el paso 9"), e.getMessage());
        assertThrows(AssertionError.class, () -> trace(PROGRAMA).step(0));
    }

    @Test
    void linesAreComparaTodasLasLineasEnOrden() {
        assertThrows(AssertionError.class, () -> trace(PROGRAMA).linesAre(1, 2));
    }
}
