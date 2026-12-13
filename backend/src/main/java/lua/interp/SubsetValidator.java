package lua.interp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Recorre el árbol de un programa antes de ejecutarlo y lista, en orden de línea, toda la
 * sintaxis que queda fuera del subconjunto del visualizador: {@code goto} y etiquetas,
 * {@code <const>}/{@code <close>}, varargs ({@code ...}) y la definición de métodos con
 * {@code :}. Llamar a un método con {@code obj:m()} sí está permitido.
 */
public final class SubsetValidator extends LuaParserBaseVisitor<Void> {

    private static final String SUFFIX = " no está soportado en el visualizador";

    /** Una construcción rechazada: su línea (desde 1) y el mensaje listo para mostrar. */
    public record Violation(int line, String message) {}

    private final List<Violation> found = new ArrayList<Violation>();

    private SubsetValidator() {}

    /** Todas las construcciones fuera del subconjunto, en orden de línea; vacía si el programa es válido. */
    public static List<Violation> validate(LuaParser.Start_Context tree) {
        SubsetValidator v = new SubsetValidator();
        v.visit(tree);
        // Orden estable: por línea, y a igual línea el orden en que se encontraron.
        v.found.sort(Comparator.comparingInt(Violation::line));
        return v.found;
    }

    private void report(org.antlr.v4.runtime.ParserRuleContext ctx, String message) {
        found.add(new Violation(ctx.getStart().getLine(), message));
    }

    @Override
    public Void visitGotoStat(LuaParser.GotoStatContext ctx) {
        report(ctx, "goto" + SUFFIX);
        return visitChildren(ctx);
    }

    @Override
    public Void visitLabelStat(LuaParser.LabelStatContext ctx) {
        report(ctx, "las etiquetas (::nombre::) no están soportadas en el visualizador");
        return visitChildren(ctx);
    }

    // attrib: ('<' NAME '>')? : solo cuenta cuando está presente
    @Override
    public Void visitAttrib(LuaParser.AttribContext ctx) {
        if (ctx.NAME() != null) report(ctx, "<" + ctx.NAME().getText() + ">" + SUFFIX);
        return visitChildren(ctx);
    }

    @Override
    public Void visitVarargExp(LuaParser.VarargExpContext ctx) {
        report(ctx, "... (varargs)" + SUFFIX);
        return visitChildren(ctx);
    }

    // parlist: namelist (',' '...')? | '...' | (vacío)
    @Override
    public Void visitParlist(LuaParser.ParlistContext ctx) {
        if (ctx.DDD() != null) report(ctx, "... (varargs)" + SUFFIX);
        return visitChildren(ctx);
    }

    // function a.b:m() ... end
    @Override
    public Void visitFunctionStat(LuaParser.FunctionStatContext ctx) {
        if (ctx.funcname().COL() != null) report(ctx, "definir métodos con ':'" + SUFFIX);
        return visitChildren(ctx);
    }
}
