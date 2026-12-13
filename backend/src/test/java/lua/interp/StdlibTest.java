package lua.interp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import lua.trace.Trace;
import lua.trace.TraceService;

import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * La librería del subconjunto contra lua5.4 real. Cada tests/stdlib/X.lua tiene su X.expected,
 * generado con lua5.4 (python3 tests/gen_stdlib.py). Se corre de dos maneras:
 * <ul>
 *   <li>con el CLI ({@code Main}, librería completa), reutilizando la comparación de las secciones;</li>
 *   <li>con el visualizador ({@link TraceService}, librería reducida), comparando la salida final;
 *       los programas {@code cli_*} (errores vía pcall, que el visualizador no permite) solo van por el CLI.</li>
 * </ul>
 */
class StdlibTest {

    private static final Path DIR = Paths.get("tests", "stdlib");

    private static List<Path> programs() throws IOException {
        try (Stream<Path> files = Files.list(DIR)) {
            List<Path> out = new ArrayList<Path>();
            files.filter(p -> p.toString().endsWith(".lua")).sorted().forEach(out::add);
            return out;
        }
    }

    private static Path expectedOf(Path lua) {
        String name = lua.getFileName().toString();
        return DIR.resolve(name.substring(0, name.length() - 4) + ".expected");
    }

    @TestFactory
    List<DynamicNode> contraLua54ConElCli() throws IOException {
        List<DynamicNode> tests = new ArrayList<DynamicNode>();
        for (Path lua : programs()) {
            tests.add(DynamicTest.dynamicTest(lua.getFileName() + " (CLI)",
                    () -> LuaTestCasesTest.check(lua, expectedOf(lua))));
        }
        return tests;
    }

    @TestFactory
    List<DynamicNode> contraLua54ConElVisualizador() throws IOException {
        List<DynamicNode> tests = new ArrayList<DynamicNode>();
        for (Path lua : programs()) {
            if (lua.getFileName().toString().startsWith("cli_")) continue;
            tests.add(DynamicTest.dynamicTest(lua.getFileName() + " (visualizador)", () -> {
                String code = new String(Files.readAllBytes(lua), StandardCharsets.UTF_8);
                String expected = new String(Files.readAllBytes(expectedOf(lua)), StandardCharsets.UTF_8);
                Trace trace = new TraceService().run(code);
                assertNull(trace.error(), String.valueOf(trace.error()));
                assertEquals("ok", trace.status());
                assertEquals(expected, trace.steps().get(trace.steps().size() - 1).stdout());
            }));
        }
        return tests;
    }
}
