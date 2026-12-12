package lua.trace;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import lua.interp.Interpreter;
import lua.interp.LuaValue;
import lua.interp.Stdlib;

import org.springframework.stereotype.Service;

/** Ejecuta un programa Lua registrando su traza. Cada llamada es independiente de las demás. */
@Service
public class TraceService {

    public Trace run(String code) {
        TraceRecorder recorder = new TraceRecorder();
        Interpreter.load(toBytes(code), "main", Stdlib.createGlobals(recorder.out()), recorder)
                .call(LuaValue.NONE);
        recorder.finish();

        List<Step> steps = new ArrayList<Step>();
        for (Step s : recorder.steps()) {
            steps.add(new Step(s.line(), s.event(), fromBytes(s.stdout())));
        }
        return new Trace("ok", null, steps);
    }

    // El intérprete trata cada char como un byte (ISO-8859-1, CLAUDE.md §2). El texto llega y sale
    // en UTF-8, así que se traduce: el fuente a sus bytes UTF-8 y la salida de vuelta a texto.
    private static String toBytes(String text) {
        return new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }

    private static String fromBytes(String bytes) {
        return new String(bytes.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }
}
