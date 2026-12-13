package lua.trace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lua.interp.Interpreter;
import lua.interp.LuaError;
import lua.interp.LuaFunction;
import lua.interp.LuaParser;
import lua.interp.LuaString;
import lua.interp.LuaSyntaxError;
import lua.interp.LuaTable;
import lua.interp.LuaValue;
import lua.interp.VisualizerLib;
import lua.interp.SubsetValidator;

import org.springframework.stereotype.Service;

/**
 * Ejecuta un programa Lua registrando su traza. Cada llamada es independiente de las demás.
 * Nunca lanza por un fallo del programa del usuario: un error de sintaxis, de runtime, el límite
 * de pasos o una recursión infinita son resultados (status distinto de "ok"), no excepciones.
 */
@Service
public class TraceService {

    // El intérprete gasta varios marcos de Java por cada llamada de Lua; el hilo de la petición
    // tiene una pila pequeña, así que se ejecuta en un hilo propio con pila grande.
    private static final long STACK_SIZE = 256L * 1024 * 1024;

    // "main:12: mensaje" -> línea 12 y mensaje
    private static final Pattern POSITIONED = Pattern.compile("^[^:\\n]*:(\\d+): (.*)$", Pattern.DOTALL);

    public Trace run(final String code) {
        final Trace[] result = new Trace[1];
        final Throwable[] failure = new Throwable[1];
        Thread runner = new Thread(null, new Runnable() {
            @Override public void run() {
                try {
                    result[0] = execute(code);
                } catch (Throwable t) {
                    failure[0] = t;
                }
            }
        }, "lua-trace", STACK_SIZE);
        runner.start();
        try {
            runner.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ejecución interrumpida", e);
        }
        if (failure[0] instanceof RuntimeException) throw (RuntimeException) failure[0];
        if (failure[0] instanceof Error) throw (Error) failure[0];
        return result[0];
    }

    private Trace execute(String code) {
        TraceRecorder recorder = new TraceRecorder();
        LuaTable globals = VisualizerLib.createGlobals(recorder.out());
        recorder.watchGlobals(globals);

        LuaParser.Start_Context tree;
        try {
            // El texto llega en UTF-8; el intérprete trabaja con bytes (ver Bytes).
            tree = Interpreter.parse(Bytes.fromText(code), true);
        } catch (LuaSyntaxError e) {
            return failed("syntax_error", e.line, Bytes.toText(e.getMessage()), recorder, false);
        }

        // Fuera del subconjunto: se rechaza antes de ejecutar nada, con todas las construcciones.
        List<SubsetValidator.Violation> violations = SubsetValidator.validate(tree);
        if (!violations.isEmpty()) {
            List<ErrorInfo> all = new ArrayList<ErrorInfo>();
            for (SubsetValidator.Violation v : violations) all.add(new ErrorInfo(v.line(), v.message()));
            return new Trace("unsupported", all.get(0), Collections.<Step>emptyList(), all);
        }

        LuaFunction chunk = Interpreter.load(tree, "main", globals, recorder);

        try {
            chunk.call(LuaValue.NONE);
            recorder.finish();
            return new Trace("ok", null, recorder.steps());
        } catch (TraceRecorder.StepLimitExceeded e) {
            return failed("step_limit", e.line, "El programa superó " + TraceRecorder.MAX_STEPS
                    + " pasos (¿bucle infinito?)", recorder, true);
        } catch (LuaError e) {
            return runtimeError(e, recorder);
        } catch (StackOverflowError e) {
            return failed("runtime_error", recorder.currentLine(),
                    "stack overflow (recursión demasiado profunda)", recorder, true);
        }
    }

    private Trace runtimeError(LuaError e, TraceRecorder recorder) {
        int line = recorder.currentLine();
        String message;
        if (e.value instanceof LuaString) {
            String text = Bytes.toText(((LuaString) e.value).value);
            Matcher m = POSITIONED.matcher(text);
            if (m.matches()) {
                line = Integer.parseInt(m.group(1));
                message = m.group(2);
            } else {
                message = text;
            }
        } else {
            message = "error con un valor de tipo " + e.value.typeName();
        }
        return failed("runtime_error", line, message, recorder, true);
    }

    /** Arma la traza de un fallo; con withSteps conserva los pasos y cierra con el paso "error". */
    private Trace failed(String status, int line, String message, TraceRecorder recorder, boolean withSteps) {
        ErrorInfo error = new ErrorInfo(line, message);
        if (!withSteps) return new Trace(status, error, Collections.<Step>emptyList());
        recorder.fail(line);
        return new Trace(status, error, recorder.steps());
    }
}
