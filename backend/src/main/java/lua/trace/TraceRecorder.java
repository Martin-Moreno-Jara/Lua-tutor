package lua.trace;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import lua.interp.ExecutionObserver;
import lua.interp.LuaBoolean;
import lua.interp.LuaClosure;
import lua.interp.LuaFloat;
import lua.interp.LuaFunction;
import lua.interp.LuaInteger;
import lua.interp.LuaNil;
import lua.interp.LuaString;
import lua.interp.LuaTable;
import lua.interp.LuaValue;
import lua.interp.Ops;
import lua.interp.Scope;

/**
 * Registra la ejecución de un programa: un {@link Step} por cada aviso del intérprete, con la
 * salida acumulada, las locales visibles y las globales del programa en ese punto. Una
 * instancia por ejecución, no se comparte entre hilos.
 *
 * <p>Uso: pasar {@link #out()} a {@code Stdlib.createGlobals}, la tabla resultante a
 * {@link #watchGlobals} y la propia instancia como observador de {@code Interpreter.load}.
 *
 * <p>Provisional hasta la tarea 3.1: hay un único frame "main"; dentro de una función muestra
 * las locales que ve esa función.
 */
public final class TraceRecorder implements ExecutionObserver {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    // ISO-8859-1: un char de Java es un byte de Lua (CLAUDE.md §2). Con autoflush lo impreso
    // llega al buffer de inmediato, así que stdout está al día en cada paso.
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.ISO_8859_1);
    private final List<Step> steps = new ArrayList<Step>();

    // Globales: las que había al empezar (nombre -> valor original) y el orden en que el
    // programa creó o cambió las demás.
    private LuaTable globals;
    private final Map<String, LuaValue> baseline = new HashMap<String, LuaValue>();
    private final LinkedHashSet<String> globalOrder = new LinkedHashSet<String>();

    // Cada tabla recibe un id estable (1, 2, 3...) la primera vez que aparece.
    private final IdentityHashMap<LuaTable, Integer> tableIds = new IdentityHashMap<LuaTable, Integer>();

    private Scope chunkScope;   // scope del primer paso: el del bloque principal del programa
    private int lastLine;

    /** Destino de print e io.write de esta ejecución. */
    public PrintStream out() {
        return out;
    }

    /** La tabla de globales del programa. Lo que ya contiene ahora no se mostrará salvo que cambie. */
    public void watchGlobals(LuaTable g) {
        globals = g;
        baseline.clear();
        for (LuaValue[] kv = g.next(LuaNil.NIL); kv != null; kv = g.next(kv[0])) {
            if (kv[0] instanceof LuaString) baseline.put(((LuaString) kv[0]).value, kv[1]);
        }
    }

    /** Pasos registrados hasta ahora, en orden. */
    public List<Step> steps() {
        return Collections.unmodifiableList(steps);
    }

    @Override
    public void beforeStatement(int line, Scope scope) {
        if (chunkScope == null) chunkScope = scope;
        lastLine = line;
        steps.add(snapshot(line, "line", line, scope));
    }

    /** Cierra la traza con el paso final "end" (sin línea): estado y salida finales del programa. */
    public void finish() {
        // Frame main detenido en la última línea ejecutada (1 si el programa estaba vacío).
        steps.add(snapshot(null, "end", Math.max(lastLine, 1), chunkScope));
    }

    private Step snapshot(Integer line, String event, int frameLine, Scope scope) {
        List<Variable> locals = new ArrayList<Variable>();
        if (scope != null) {
            for (Map.Entry<String, LuaValue> e : scope.visible().entrySet()) {
                locals.add(new Variable(e.getKey(), value(e.getValue())));
            }
        }
        List<Frame> stack = Collections.singletonList(new Frame("main", frameLine, locals));
        Map<String, Object> heap = Collections.emptyMap();
        return new Step(line, event, stack, globals(), heap,
                Bytes.toText(buffer.toString(StandardCharsets.ISO_8859_1)));
    }

    private List<Variable> globals() {
        List<Variable> out = new ArrayList<Variable>();
        if (globals == null) return out;
        for (LuaValue[] kv = globals.next(LuaNil.NIL); kv != null; kv = globals.next(kv[0])) {
            if (!(kv[0] instanceof LuaString)) continue;
            String name = ((LuaString) kv[0]).value;
            if (!baseline.containsKey(name) || baseline.get(name) != kv[1]) globalOrder.add(name);
        }
        for (String name : globalOrder) {
            LuaValue v = globals.rawget(LuaValue.of(name));
            boolean untouched = baseline.containsKey(name) && baseline.get(name) == v;
            if (v != LuaNil.NIL && !untouched) out.add(new Variable(Bytes.toText(name), value(v)));
        }
        return out;
    }

    private Value value(LuaValue v) {
        if (v == LuaNil.NIL) return Value.nil();
        if (v instanceof LuaBoolean) return Value.bool(((LuaBoolean) v).value);
        if (v instanceof LuaInteger) return Value.integer(((LuaInteger) v).value);
        if (v instanceof LuaFloat) return Value.floating(Ops.tostring(v));
        if (v instanceof LuaString) return Value.string(Bytes.toText(((LuaString) v).value));
        if (v instanceof LuaTable) return Value.table(tableId((LuaTable) v));
        if (v instanceof LuaClosure) {
            LuaClosure c = (LuaClosure) v;
            return Value.function(c.name() == null ? "anónima" : c.name(), c.line());
        }
        if (v instanceof LuaFunction) return Value.function("nativa", null);
        return Value.other(v.typeName());
    }

    private int tableId(LuaTable t) {
        Integer id = tableIds.get(t);
        if (id == null) {
            id = tableIds.size() + 1;
            tableIds.put(t, id);
        }
        return id;
    }
}
