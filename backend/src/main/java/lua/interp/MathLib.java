package lua.interp;

import java.util.Random;

/** Las funciones de math del subconjunto: floor, ceil, abs, max, min, sqrt, huge, pi y random. */
final class MathLib {
    private MathLib() {}

    /** Instala math en t; random usa rnd (con semilla fija el visualizador es reproducible). */
    static void install(LuaTable t, final Random rnd) {
        Stdlib.set(t, "pi", LuaValue.of(Math.PI));
        Stdlib.set(t, "huge", LuaValue.of(Double.POSITIVE_INFINITY));

        Stdlib.set(t, "floor", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                LuaValue n = Args.checkNumber(args, 0, "floor");
                return Stdlib.one(n instanceof LuaInteger ? n : toInteger(Math.floor(((LuaFloat) n).value)));
            }
        });
        Stdlib.set(t, "ceil", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                LuaValue n = Args.checkNumber(args, 0, "ceil");
                return Stdlib.one(n instanceof LuaInteger ? n : toInteger(Math.ceil(((LuaFloat) n).value)));
            }
        });
        Stdlib.set(t, "abs", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                LuaValue n = Args.checkNumber(args, 0, "abs");
                return Stdlib.one(n instanceof LuaInteger ? LuaValue.of(Math.abs(((LuaInteger) n).value))
                        : LuaValue.of(Math.abs(((LuaFloat) n).value)));
            }
        });
        Stdlib.set(t, "sqrt", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(LuaValue.of(Math.sqrt(Args.checkDouble(args, 0, "sqrt"))));
            }
        });
        Stdlib.set(t, "max", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(extreme(args, "max", true));
            }
        });
        Stdlib.set(t, "min", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                return Stdlib.one(extreme(args, "min", false));
            }
        });
        // random(): float en [0,1); random(m): entero en [1,m]; random(m,n): entero en [m,n].
        Stdlib.set(t, "random", new LuaFunction() {
            @Override public LuaValue[] call(LuaValue[] args) {
                long low, up;
                switch (args.length) {
                    case 0: return Stdlib.one(LuaValue.of(rnd.nextDouble()));
                    case 1:
                        low = 1;
                        up = Args.checkInteger(args, 0, "random");
                        if (up == 0) return Stdlib.one(LuaValue.of(rnd.nextLong()));   // random(0): un entero cualquiera
                        break;
                    case 2:
                        low = Args.checkInteger(args, 0, "random");
                        up = Args.checkInteger(args, 1, "random");
                        break;
                    default: throw new LuaError("wrong number of arguments");
                }
                if (low > up) throw Args.bad(0, "random", "interval is empty");
                long range = up - low + 1;
                long r = range > 0 ? low + Math.floorMod(rnd.nextLong(), range) : rnd.nextLong();
                return Stdlib.one(LuaValue.of(r));
            }
        });
    }

    // El máximo o mínimo conserva el tipo original del ganador (max(1, 2.5) es 2.5; max(2, 1.5) es 2).
    private static LuaValue extreme(LuaValue[] args, String fname, boolean max) {
        Args.checkAny(args, 0, fname);
        LuaValue best = Args.checkNumber(args, 0, fname);
        for (int i = 1; i < args.length; i++) {
            LuaValue v = Args.checkNumber(args, i, fname);
            int cmp = compare(v, best);
            if (max ? cmp > 0 : cmp < 0) best = v;
        }
        return best;
    }

    private static int compare(LuaValue a, LuaValue b) {
        if (a instanceof LuaInteger && b instanceof LuaInteger) {
            return Long.compare(((LuaInteger) a).value, ((LuaInteger) b).value);
        }
        return Double.compare(num(a), num(b));
    }

    private static double num(LuaValue v) {
        return v instanceof LuaInteger ? (double) ((LuaInteger) v).value : ((LuaFloat) v).value;
    }

    // Un flotante ya redondeado pasa a entero si cabe; si no (inf, nan, 1e300) sigue siendo flotante.
    private static LuaValue toInteger(double d) {
        if (d >= -9.223372036854775808e18 && d < 9.223372036854775808e18) return LuaValue.of((long) d);
        return LuaValue.of(d);
    }
}
