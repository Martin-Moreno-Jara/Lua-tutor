package lua.trace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Las fixtures de shared/fixtures son el contrato que usa el frontend: el backend debe producir
 * exactamente esa traza para cada programa. Solo se listan las que ya puede producir; fact
 * (pila de llamadas, tarea 3.1) y table (heap y table.insert, tareas 4.1 y 6.2) se suman después.
 */
class FixturesTest {

    private static final Path FIXTURES = Paths.get("..", "shared", "fixtures");
    private static final ObjectMapper JSON = new ObjectMapper();

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "hello", "vars" })
    void elBackendProduceExactamenteLaTrazaDeLaFixture(String name) throws Exception {
        String code = new String(Files.readAllBytes(FIXTURES.resolve(name + ".lua")), StandardCharsets.UTF_8);
        JsonNode expected = JSON.readTree(FIXTURES.resolve(name + ".json").toFile());
        JsonNode actual = JSON.valueToTree(new TraceService().run(code));
        assertEquals(expected.toPrettyString(), actual.toPrettyString(), "traza distinta de " + name + ".json");
    }
}
