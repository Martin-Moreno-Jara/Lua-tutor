package lua.interp;

import java.io.PrintStream;
import java.util.Random;

/**
 * La tabla de globales del visualizador: solo la librería del subconjunto (print, type, tostring,
 * tonumber, ipairs, pairs, table.insert/remove, string y math). Todo lo demás de la librería
 * estándar de Lua existe como una función que, al llamarla, falla con
 * "'nombre' no está soportado en el visualizador", en la línea de la llamada; así el usuario ve
 * qué no puede usar en vez de un confuso "attempt to call a nil value".
 * El CLI ({@link Stdlib#createGlobals()}) conserva la librería completa.
 */
public final class VisualizerLib {
    private VisualizerLib() {}

    /** Semilla fija de math.random: la misma ejecución da siempre la misma traza. */
    public static final long RANDOM_SEED = 42;

    private static final String[] UNSUPPORTED_GLOBALS = {
        "assert", "collectgarbage", "dofile", "error", "getmetatable", "load", "loadfile", "next",
        "pcall", "rawequal", "rawget", "rawlen", "rawset", "require", "select", "setmetatable", "xpcall",
    };
    private static final String[] UNSUPPORTED_STRING = {
        "byte", "char", "dump", "find", "gmatch", "gsub", "match", "pack", "packsize", "reverse", "unpack",
    };
    private static final String[] UNSUPPORTED_TABLE = { "concat", "move", "pack", "sort", "unpack" };
    private static final String[] UNSUPPORTED_MATH = {
        "acos", "asin", "atan", "cos", "exp", "fmod", "log", "modf", "sin", "tan", "tointeger", "type", "ult",
    };
    private static final String[][] UNSUPPORTED_LIBS = {
        { "coroutine", "close", "create", "isyieldable", "resume", "running", "status", "wrap", "yield" },
        { "io", "close", "flush", "input", "lines", "open", "output", "popen", "read", "tmpfile", "type", "write" },
        { "os", "clock", "date", "difftime", "execute", "exit", "getenv", "remove", "rename", "setlocale", "time", "tmpname" },
        { "debug", "debug", "gethook", "getinfo", "getlocal", "getmetatable", "traceback", "sethook", "setmetatable" },
        { "utf8", "char", "codepoint", "codes", "len", "offset" },
    };

    /** Globales nuevas para una ejecución; print escribe en stdout. */
    public static LuaTable createGlobals(PrintStream stdout) {
        LuaTable full = Stdlib.createGlobals(stdout);
        LuaTable g = new LuaTable();
        for (String name : new String[] { "print", "type", "tostring", "tonumber", "ipairs", "pairs" }) {
            Stdlib.set(g, name, full.rawget(LuaValue.of(name)));
        }
        for (String name : UNSUPPORTED_GLOBALS) Stdlib.set(g, name, unsupported(name));

        LuaTable table = new LuaTable();
        LuaTable fullTable = (LuaTable) full.rawget(LuaValue.of("table"));
        Stdlib.set(table, "insert", fullTable.rawget(LuaValue.of("insert")));
        Stdlib.set(table, "remove", fullTable.rawget(LuaValue.of("remove")));
        stubs(table, "table", UNSUPPORTED_TABLE);
        Stdlib.set(g, "table", table);

        LuaTable string = new LuaTable();
        StringLib.install(string);
        stubs(string, "string", UNSUPPORTED_STRING);
        Stdlib.set(g, "string", string);

        LuaTable math = new LuaTable();
        MathLib.install(math, new Random(RANDOM_SEED));
        stubs(math, "math", UNSUPPORTED_MATH);
        Stdlib.set(g, "math", math);

        for (String[] lib : UNSUPPORTED_LIBS) {
            LuaTable t = new LuaTable();
            String[] names = new String[lib.length - 1];
            System.arraycopy(lib, 1, names, 0, names.length);
            stubs(t, lib[0], names);
            Stdlib.set(g, lib[0], t);
        }
        return g;
    }

    private static void stubs(LuaTable t, String lib, String[] names) {
        for (String name : names) Stdlib.set(t, name, unsupported(lib + "." + name));
    }

    private static LuaFunction unsupported(final String name) {
        return new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                throw new LuaError(LuaError.asBytes("'" + name + "' no está soportado en el visualizador"));
            }
        };
    }
}
