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
import lua.interp.LuaError;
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
 * <p>Mantiene la pila de frames: "main" abajo y uno más por cada función del usuario en curso
 * (evento "call" al entrar, "return" al salir). Cada frame guarda su scope y la última línea en
 * que estuvo, de modo que los frames inferiores muestran su llamada pendiente.
 */
public final class TraceRecorder implements ExecutionObserver {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    // ISO-8859-1: un char de Java es un byte de Lua (CLAUDE.md §2). Con autoflush lo impreso
    // llega al buffer de inmediato, así que stdout está al día en cada paso.
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.ISO_8859_1);
    private final List<Step> steps = new ArrayList<Step>();

    /** Pasos máximos de una traza, contando el último (end o error). */
    public static final int MAX_STEPS = 1000;
    /** Frames máximos apilados (sin contar main): más allá es recursión infinita. */
    public static final int MAX_DEPTH = 200;

    /** Se lanza al intentar registrar un paso más allá del límite; la atrapa {@link TraceService}. */
    public static final class StepLimitExceeded extends RuntimeException {
        public final int line;

        StepLimitExceeded(int line) {
            super(null, null, false, false);
            this.line = line;
        }
    }

    // Globales: las que había al empezar (nombre -> valor original) y el orden en que el
    // programa creó o cambió las demás.
    private LuaTable globals;
    private final Map<String, LuaValue> baseline = new HashMap<String, LuaValue>();
    private final LinkedHashSet<String> globalOrder = new LinkedHashSet<String>();

    // Cada tabla recibe un id estable (1, 2, 3...) la primera vez que aparece.
    private final IdentityHashMap<LuaTable, Integer> tableIds = new IdentityHashMap<LuaTable, Integer>();
    private final Map<Integer, LuaTable> tablesById = new HashMap<Integer, LuaTable>();

    /** Un frame en curso: su nombre, la última línea en que estuvo y el scope de esa línea. */
    private static final class ActiveFrame {
        final String name;
        final Scope root;   // scope de la llamada: de aquí hacia adentro son sus locales; null en main
        int line;
        Scope scope;

        ActiveFrame(String name, int line, Scope root) {
            this.name = name;
            this.line = line;
            this.root = root;
            this.scope = root;
        }
    }

    private final List<ActiveFrame> frames = new ArrayList<ActiveFrame>();
    private String pendingCallee;   // pista de callingAs para el siguiente enterFunction

    public TraceRecorder() {
        frames.add(new ActiveFrame("main", 0, null));
    }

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
        checkLimit(line);
        ActiveFrame top = top();
        top.line = line;
        top.scope = scope;
        steps.add(snapshot(line, "line", null));
    }

    @Override
    public void callingAs(String calleeName) {
        pendingCallee = calleeName;
    }

    @Override
    public void enterFunction(LuaClosure function, Scope scope) {
        if (frames.size() > MAX_DEPTH) {
            pendingCallee = null;
            LuaError e = new LuaError(LuaError.asBytes("main:" + top().line + ": stack overflow (recursión demasiado profunda)"));
            e.positioned = true;
            throw e;
        }
        checkLimit(function.line());
        String name = pendingCallee != null ? pendingCallee
                : function.name() != null ? function.name() : "función anónima";
        pendingCallee = null;
        frames.add(new ActiveFrame(name, function.line(), scope));
        steps.add(snapshot(function.line(), "call", null));
    }

    @Override
    public void exitFunction(LuaValue[] returnValues) {
        checkLimit(top().line);
        List<Value> values = new ArrayList<Value>();
        for (LuaValue v : returnValues) values.add(value(v));
        // El frame que sale sigue en la pila en este paso; desaparece en el siguiente.
        steps.add(snapshot(top().line, "return", values));
        frames.remove(frames.size() - 1);
    }

    /** Cierra la traza con el paso final "end" (sin línea): estado y salida finales del programa. */
    public void finish() {
        ActiveFrame main = frames.get(0);
        if (main.line < 1) main.line = 1;   // programa vacío
        steps.add(snapshot(null, "end", null));
    }

    /** Cierra la traza con el paso final "error": el estado en que quedó el programa al fallar. */
    public void fail(int line) {
        top().line = line;
        steps.add(snapshot(line, "error", null));
    }

    /** La línea en que está detenido el frame actual (1 si aún no se ejecutó nada). */
    public int currentLine() {
        return Math.max(top().line, 1);
    }

    // Deja siempre lugar para el paso final (end o error): los demás pasos llegan hasta MAX_STEPS - 1.
    private void checkLimit(int line) {
        if (steps.size() >= MAX_STEPS - 1) throw new StepLimitExceeded(line);
    }

    private ActiveFrame top() {
        return frames.get(frames.size() - 1);
    }

    private Step snapshot(Integer line, String event, List<Value> returnValues) {
        List<Frame> stack = new ArrayList<Frame>();
        for (int i = 0; i < frames.size(); i++) {
            ActiveFrame f = frames.get(i);
            List<Variable> locals = new ArrayList<Variable>();
            if (f.scope != null) {
                for (Map.Entry<String, LuaValue> e : f.scope.visibleFrom(f.root).entrySet()) {
                    locals.add(new Variable(e.getKey(), value(e.getValue())));
                }
            }
            boolean exiting = returnValues != null && i == frames.size() - 1;
            stack.add(new Frame(f.name, f.line, locals, exiting ? returnValues : null));
        }
        List<Variable> globals = globals();
        return new Step(line, event, stack, globals, heap(stack, globals),
                Bytes.toText(buffer.toString(StandardCharsets.ISO_8859_1)));
    }

    /**
     * Las tablas alcanzables desde las locales de todos los frames, los valores de retorno y las
     * globales, incluidas las anidadas, ordenadas por id. Se recorre con una cola y un conjunto
     * de ya vistas, así que las referencias circulares terminan.
     */
    private Map<String, HeapTable> heap(List<Frame> stack, List<Variable> globals) {
        List<Value> roots = new ArrayList<Value>();
        for (Frame f : stack) {
            for (Variable v : f.locals()) roots.add(v.value());
            if (f.returnValues() != null) roots.addAll(f.returnValues());
        }
        for (Variable v : globals) roots.add(v.value());

        Map<Integer, HeapTable> byId = new java.util.TreeMap<Integer, HeapTable>();
        java.util.ArrayDeque<Value> pending = new java.util.ArrayDeque<Value>(roots);
        while (!pending.isEmpty()) {
            Value v = pending.poll();
            if (!"table".equals(v.type()) || byId.containsKey(v.ref())) continue;
            List<HeapEntry> entries = new ArrayList<HeapEntry>();
            LuaTable t = tablesById.get(v.ref());
            for (LuaValue[] kv = t.next(LuaNil.NIL); kv != null; kv = t.next(kv[0])) {
                HeapEntry e = new HeapEntry(value(kv[0]), value(kv[1]));
                entries.add(e);
                pending.add(e.key());
                pending.add(e.value());
            }
            byId.put(v.ref(), new HeapTable(entries));
        }
        Map<String, HeapTable> heap = new java.util.LinkedHashMap<String, HeapTable>();
        for (Map.Entry<Integer, HeapTable> e : byId.entrySet()) heap.put(String.valueOf(e.getKey()), e.getValue());
        return heap;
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
            tablesById.put(id, t);
        }
        return id;
    }
}
