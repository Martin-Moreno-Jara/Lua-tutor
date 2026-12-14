package lua.interp;

/** Validación de argumentos de las funciones nativas, con los mismos mensajes que lua5.4. */
final class Args {
    private Args() {}

    static LuaError bad(int i, String fname, String detail) {
        return new LuaError("bad argument #" + (i + 1) + " to '" + fname + "' (" + detail + ")");
    }

    /** Nombre del tipo del argumento i para los mensajes: "no value" si no se pasó. */
    static String typeAt(LuaValue[] args, int i) {
        return i < args.length ? args[i].typeName() : "no value";
    }

    static void checkAny(LuaValue[] args, int i, String fname) {
        if (i >= args.length) throw bad(i, fname, "value expected");
    }

    static LuaTable checkTable(LuaValue[] args, int i, String fname) {
        LuaValue v = LuaFunction.arg(args, i);
        if (v instanceof LuaTable) return (LuaTable) v;
        throw bad(i, fname, "table expected, got " + typeAt(args, i));
    }

    /** Un string; los números se convierten a su texto, como hace Lua. */
    static String checkString(LuaValue[] args, int i, String fname) {
        LuaValue v = LuaFunction.arg(args, i);
        if (v instanceof LuaString) return ((LuaString) v).value;
        if (v instanceof LuaInteger || v instanceof LuaFloat) return Ops.tostring(v);
        throw bad(i, fname, "string expected, got " + typeAt(args, i));
    }

    /** Un número (entero o flotante); un string que se lee como número se convierte. */
    static LuaValue checkNumber(LuaValue[] args, int i, String fname) {
        LuaValue v = LuaFunction.arg(args, i);
        if (v instanceof LuaInteger || v instanceof LuaFloat) return v;
        if (v instanceof LuaString) {
            LuaValue n = Ops.toNumber(v);
            if (n != null) return n;
        }
        throw bad(i, fname, "number expected, got " + typeAt(args, i));
    }

    static double checkDouble(LuaValue[] args, int i, String fname) {
        LuaValue n = checkNumber(args, i, fname);
        return n instanceof LuaInteger ? (double) ((LuaInteger) n).value : ((LuaFloat) n).value;
    }

    /** Un entero; un flotante con valor entero exacto (2.0) también vale. */
    static long checkInteger(LuaValue[] args, int i, String fname) {
        LuaValue n = checkNumber(args, i, fname);
        if (n instanceof LuaInteger) return ((LuaInteger) n).value;
        double d = ((LuaFloat) n).value;
        if (d == Math.floor(d) && d >= -9.223372036854775808e18 && d < 9.223372036854775808e18) return (long) d;
        throw bad(i, fname, "number has no integer representation");
    }

    static long optInteger(LuaValue[] args, int i, String fname, long dflt) {
        return LuaFunction.arg(args, i) == LuaNil.NIL ? dflt : checkInteger(args, i, fname);
    }
}
