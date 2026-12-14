package lua.interp;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Las funciones de string del subconjunto: len, sub, upper, lower, rep y format (%d, %s, %f, %%).
 * {@link #TABLE} es la tabla a la que van los métodos de string ({@code ("a"):upper()}).
 * Un char de Java es un byte de Lua, así que upper y lower solo cambian las letras ASCII.
 */
final class StringLib {
    private StringLib() {}

    /** Resultado máximo de rep: más allá se rechaza, para no agotar la memoria del servidor. */
    private static final long MAX_REP = 1L << 24;

    static final LuaTable TABLE = new LuaTable();
    static { install(TABLE); }

    static void install(LuaTable t) {
        Stdlib.set(t, "len", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(LuaValue.of((long) Args.checkString(args, 0, "len").length()));
            }
        });
        Stdlib.set(t, "sub", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                String s = Args.checkString(args, 0, "sub");
                long l = s.length();
                long i = Args.optInteger(args, 1, "sub", 1);
                long j = Args.optInteger(args, 2, "sub", -1);
                long start = i > 0 ? i : i == 0 ? 1 : i < -l ? 1 : l + i + 1;
                long end = j > l ? l : j >= 0 ? j : j < -l ? 0 : l + j + 1;
                return Stdlib.one(LuaValue.of(start <= end ? s.substring((int) start - 1, (int) end) : ""));
            }
        });
        Stdlib.set(t, "upper", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(LuaValue.of(ascii(Args.checkString(args, 0, "upper"), true)));
            }
        });
        Stdlib.set(t, "lower", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(LuaValue.of(ascii(Args.checkString(args, 0, "lower"), false)));
            }
        });
        Stdlib.set(t, "rep", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                String s = Args.checkString(args, 0, "rep");
                long n = Args.checkInteger(args, 1, "rep");
                String sep = LuaFunction.arg(args, 2) == LuaNil.NIL ? "" : Args.checkString(args, 2, "rep");
                if (n <= 0) return Stdlib.one(LuaValue.of(""));
                if ((s.length() + sep.length()) * n > MAX_REP) throw new LuaError("resulting string too large");
                StringBuilder sb = new StringBuilder();
                for (long k = 0; k < n; k++) {
                    if (k > 0) sb.append(sep);
                    sb.append(s);
                }
                return Stdlib.one(LuaValue.of(sb.toString()));
            }
        });
        Stdlib.set(t, "format", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(LuaValue.of(format(Args.checkString(args, 0, "format"), args)));
            }
        });
    }

    private static String ascii(String s, boolean upper) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (upper && c >= 'a' && c <= 'z') c = (char) (c - 32);
            else if (!upper && c >= 'A' && c <= 'Z') c = (char) (c + 32);
            sb.append(c);
        }
        return sb.toString();
    }

    // ---- format ----

    /** string.format: %d (y %i), %s, %f, %%, con banderas "-+ 0", ancho y precisión como en C. */
    static String format(String fmt, LuaValue[] args) {
        StringBuilder out = new StringBuilder();
        int next = 1;                                  // siguiente argumento (0 es el formato)
        int n = fmt.length();
        for (int i = 0; i < n; i++) {
            char c = fmt.charAt(i);
            if (c != '%') {
                out.append(c);
                continue;
            }
            int start = i++;
            if (i < n && fmt.charAt(i) == '%') {
                out.append('%');
                continue;
            }
            boolean left = false, plus = false, space = false, zero = false;
            for (; i < n && "-+ #0".indexOf(fmt.charAt(i)) >= 0; i++) {
                char f = fmt.charAt(i);
                if (f == '-') left = true;
                else if (f == '+') plus = true;
                else if (f == ' ') space = true;
                else if (f == '0') zero = true;
            }
            int width = 0, digits = 0;
            for (; i < n && Character.isDigit(fmt.charAt(i)) && digits < 2; i++, digits++) {
                width = width * 10 + (fmt.charAt(i) - '0');
            }
            int precision = -1;
            if (i < n && fmt.charAt(i) == '.') {
                i++;
                precision = 0;
                for (digits = 0; i < n && Character.isDigit(fmt.charAt(i)) && digits < 2; i++, digits++) {
                    precision = precision * 10 + (fmt.charAt(i) - '0');
                }
            }
            char conv = i < n ? fmt.charAt(i) : '\0';
            if (conv != 'd' && conv != 'i' && conv != 's' && conv != 'f') {
                throw new LuaError("invalid conversion '" + fmt.substring(start, Math.min(i + 1, n)) + "' to 'format'");
            }
            if (next >= args.length) throw Args.bad(next, "format", "no value");

            String sign = "";
            String body;
            boolean numeric = true;
            if (conv == 's') {
                body = Ops.tostring(args[next]);
                if (precision >= 0 && precision < body.length()) body = body.substring(0, precision);
                numeric = false;
            } else if (conv == 'f') {
                double d = Args.checkDouble(args, next, "format");
                boolean negative = Double.doubleToRawLongBits(d) < 0;
                sign = negative ? "-" : plus ? "+" : space ? " " : "";
                if (Double.isInfinite(d)) {
                    body = "inf";
                    zero = false;
                } else if (Double.isNaN(d)) {
                    body = "nan";
                    zero = false;
                } else {
                    // El valor exacto del double, redondeado como C: al más cercano y, en empate, al par.
                    body = new BigDecimal(d).abs().setScale(precision < 0 ? 6 : precision, RoundingMode.HALF_EVEN)
                            .toPlainString();
                }
            } else {
                long v = Args.checkInteger(args, next, "format");
                sign = v < 0 ? "-" : plus ? "+" : space ? " " : "";
                body = v < 0 ? Long.toString(v).substring(1) : Long.toString(v);
                if (precision >= 0) {
                    zero = false;
                    while (body.length() < precision) body = "0" + body;
                }
            }
            next++;

            int pad = width - sign.length() - body.length();
            if (pad > 0 && left) out.append(sign).append(body).append(" ".repeat(pad));
            else if (pad > 0 && zero && numeric) out.append(sign).append("0".repeat(pad)).append(body);
            else if (pad > 0) out.append(" ".repeat(pad)).append(sign).append(body);
            else out.append(sign).append(body);
        }
        return out.toString();
    }
}
