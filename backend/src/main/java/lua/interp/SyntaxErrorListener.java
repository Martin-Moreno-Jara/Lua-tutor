package lua.interp;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

/** Convierte el primer error de ANTLR en un {@link LuaSyntaxError} con el mensaje en español. */
final class SyntaxErrorListener extends BaseErrorListener {

    // "mismatched input 'x' expecting {A, B}", "extraneous input ...", "missing X at 'y'", ...
    private static final Pattern MISMATCHED = Pattern.compile("(mismatched|extraneous) input (.+?)(?: expecting (.+))?");
    private static final Pattern MISSING = Pattern.compile("missing (.+?) at (.+)");
    private static final Pattern NO_VIABLE = Pattern.compile("no viable alternative at input (.+)");
    private static final Pattern TOKEN = Pattern.compile("token recognition error at: (.+)");

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine,
                            String msg, RecognitionException e) {
        throw new LuaSyntaxError(line, translate(msg));
    }

    static String translate(String msg) {
        Matcher m = TOKEN.matcher(msg);
        if (m.matches()) return "carácter no reconocido " + eof(m.group(1));
        m = MISMATCHED.matcher(msg);
        if (m.matches()) {
            String found = eof(m.group(2));
            String expecting = m.group(3);
            String hint = expecting == null || expecting.startsWith("{") && expecting.split(",").length > 4
                    ? "se esperaba una construcción distinta"
                    : "se esperaba " + eof(expecting.replaceAll("[{}]", ""));
            return "entrada inesperada " + found + "; " + hint;
        }
        m = MISSING.matcher(msg);
        if (m.matches()) return "falta " + eof(m.group(1)) + " antes de " + eof(m.group(2));
        m = NO_VIABLE.matcher(msg);
        if (m.matches()) return "no se entiende " + eof(m.group(1));
        return msg;
    }

    private static String eof(String s) {
        return s.replace("'<EOF>'", "el fin del programa").replace("<EOF>", "el fin del programa");
    }
}
