package lua.interp;

// Contrato §5.6 (dueño: A). API pública del intérprete.

import org.antlr.v4.runtime.*;

public class Interpreter {
    // Posición en curso, por hilo (cada corrutina corre en su propio hilo).
    // A las actualiza al evaluar cada sentencia y cada llamada a función.
    static final ThreadLocal<Integer> LINE = new ThreadLocal<Integer>() {
        @Override 
        protected Integer initialValue() { return 0; }
    };
    static final ThreadLocal<String> CHUNK = new ThreadLocal<String>() {
        @Override 
        protected String initialValue() { return "?"; }
    };

    private Interpreter() {}

    // Parsea code y devuelve el chunk como función. env es la tabla de globales (_ENV).
    // chunkName: ruta del archivo, "stdin", o [string "..."] para load.
    public static LuaFunction load(String code, String chunkName, LuaTable env) {
        return load(code, chunkName, env, ExecutionObserver.NONE);
    }

    // Igual que load, pero observer recibe la línea de cada sentencia antes de ejecutarla
    // (también las de las funciones definidas dentro del chunk).
    public static LuaFunction load(String code, final String chunkName, final LuaTable env,
                                   final ExecutionObserver observer) {
        return load(code, chunkName, env, observer, false);
    }

    // Igual que load, pero con strictSyntax el primer error de sintaxis lanza LuaSyntaxError
    // (línea y mensaje en español) en vez de imprimirse en stderr y seguir con lo recuperado.
    public static LuaFunction load(String code, final String chunkName, final LuaTable env,
                                   final ExecutionObserver observer, boolean strictSyntax) {
        return load(parse(code, strictSyntax), chunkName, env, observer);
    }

    // Parsea code. Con strictSyntax el primer error de sintaxis lanza LuaSyntaxError.
    public static LuaParser.Start_Context parse(String code, boolean strictSyntax) {
        LuaLexer lexer = new LuaLexer(CharStreams.fromString(code));
        LuaParser parser = new LuaParser(new CommonTokenStream(lexer));
        if (strictSyntax) {
            lexer.removeErrorListeners();
            lexer.addErrorListener(new SyntaxErrorListener());
            parser.removeErrorListeners();
            parser.addErrorListener(new SyntaxErrorListener());
        }
        return parser.start_();
    }

    // Igual que load, pero sobre un árbol ya parseado (para validarlo antes de ejecutar).
    public static LuaFunction load(final LuaParser.Start_Context tree, final String chunkName, final LuaTable env,
                                   final ExecutionObserver observer) {
        return new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                CHUNK.set(chunkName);
                LINE.set(0);
                // Un Evaluator por ejecución: scope y varargs son locales a esta llamada.
                Evaluator ev = new Evaluator(env, chunkName, new Scope(null), args, observer);
                try {
                    ev.visit(tree);
                    return LuaValue.NONE;          // terminó sin 'return'
                } catch (ControlSignal.Return r) {
                    return r.values;               // 'return' al nivel del chunk
                }
            }
        };
    }

    // Línea de la llamada o sentencia en curso en este hilo.
    public static int currentLine() { return LINE.get(); }

    // Nombre del chunk en curso en este hilo.
    public static String currentChunk() { return CHUNK.get(); }
}
