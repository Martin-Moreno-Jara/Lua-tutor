package lua.trace;

import lua.interp.Interpreter;
import lua.interp.LuaTable;
import lua.interp.LuaValue;
import lua.interp.Stdlib;

import org.springframework.stereotype.Service;

/** Ejecuta un programa Lua registrando su traza. Cada llamada es independiente de las demás. */
@Service
public class TraceService {

    public Trace run(String code) {
        TraceRecorder recorder = new TraceRecorder();
        LuaTable globals = Stdlib.createGlobals(recorder.out());
        recorder.watchGlobals(globals);
        // El texto llega en UTF-8; el intérprete trabaja con bytes (ver Bytes).
        Interpreter.load(Bytes.fromText(code), "main", globals, recorder).call(LuaValue.NONE);
        recorder.finish();
        return new Trace("ok", null, recorder.steps());
    }
}
