package lua.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Los ejemplos precargados de la demo (shared/examples) se ejecutan con el status esperado y la
 * salida esperada, para que un cambio de último minuto no rompa la demo. El frontend carga
 * exactamente estos mismos archivos.
 */
class ExamplesTest {

    private static final Path DIR = Paths.get("..", "shared", "examples");

    private static JsonNode manifest() throws Exception {
        return new ObjectMapper().readTree(DIR.resolve("examples.json").toFile());
    }

    private static String code(String id) throws Exception {
        return new String(Files.readAllBytes(DIR.resolve(id + ".lua")), StandardCharsets.UTF_8);
    }

    private static String finalStdout(Trace t) {
        return t.steps().get(t.steps().size() - 1).stdout();
    }

    @Test
    void elManifiestoListaLosSeisEjemplosDeLaDemoEnOrden() throws Exception {
        List<String> ids = new ArrayList<String>();
        for (JsonNode e : manifest()) ids.add(e.get("id").asText());
        assertEquals(List.of("factorial", "bubble-sort", "min-max", "pairs", "runtime-error", "unsupported"), ids);
    }

    @Test
    void todoArchivoLuaDeEjemplosEstaEnElManifiesto() throws Exception {
        List<String> listed = new ArrayList<String>();
        for (JsonNode e : manifest()) listed.add(e.get("id").asText() + ".lua");
        try (Stream<Path> files = Files.list(DIR)) {
            files.filter(p -> p.toString().endsWith(".lua"))
                 .forEach(p -> assertTrue(listed.contains(p.getFileName().toString()), p + " no está en examples.json"));
        }
    }

    @TestFactory
    List<DynamicTest> cadaEjemploSeEjecutaConElStatusEsperado() throws Exception {
        List<DynamicTest> tests = new ArrayList<DynamicTest>();
        for (JsonNode e : manifest()) {
            final String id = e.get("id").asText();
            final String status = e.get("status").asText();
            tests.add(DynamicTest.dynamicTest(id + " → " + status, () -> {
                Trace t = new TraceService().run(code(id));
                assertEquals(status, t.status(), String.valueOf(t.error()));
                assertTrue(t.steps().size() <= 1000);
            }));
        }
        return tests;
    }

    // ---- la salida de los ejemplos que terminan bien ----

    @Test
    void factorialImprime24() throws Exception {
        assertEquals("24\n", finalStdout(new TraceService().run(code("factorial"))));
    }

    @Test
    void bubbleSortDejaLaTablaOrdenada() throws Exception {
        Trace t = new TraceService().run(code("bubble-sort"));
        assertEquals("1\t2\t3\t5\t8\t9\n", finalStdout(t));
        assertTrue(t.steps().size() > 50, "debería tener bastantes pasos para ser buena demo");
    }

    @Test
    void minMaxRetornaDosValores() throws Exception {
        Trace t = new TraceService().run(code("min-max"));
        assertEquals("2\t9\n", finalStdout(t));
        boolean dosValores = t.steps().stream().anyMatch(s -> "return".equals(s.event())
                && s.stack().get(s.stack().size() - 1).returnValues() != null
                && s.stack().get(s.stack().size() - 1).returnValues().size() == 2);
        assertTrue(dosValores, "debe haber un paso return con 2 valores");
    }

    @Test
    void pairsRecorreElDiccionario() throws Exception {
        assertEquals("ana\t30\nluis\t25\neva\t41\ntotal\t96\n", finalStdout(new TraceService().run(code("pairs"))));
    }

    @Test
    void elErrorDeRuntimeConservaLaSalidaPreviaYSenalaLaLineaDelFallo() throws Exception {
        Trace t = new TraceService().run(code("runtime-error"));
        assertEquals("runtime_error", t.status());
        assertEquals(4, t.error().line());
        assertEquals("antes del error\n", finalStdout(t));
        assertFalse(t.steps().isEmpty());
    }

    @Test
    void laConstruccionNoSoportadaSeRechazaSinEjecutarNada() throws Exception {
        Trace t = new TraceService().run(code("unsupported"));
        assertEquals("unsupported", t.status());
        assertEquals(2, t.error().line());
        assertEquals(0, t.steps().size());
    }
}
