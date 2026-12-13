package lua.interp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** El validador recorre el árbol y lista, en orden, todo lo que queda fuera del subconjunto. */
class SubsetValidatorTest {

    private static List<SubsetValidator.Violation> check(String code) {
        return SubsetValidator.validate(Interpreter.parse(code, true));
    }

    private static String texts(List<SubsetValidator.Violation> vs) {
        StringBuilder sb = new StringBuilder();
        for (SubsetValidator.Violation v : vs) sb.append(v.line()).append(':').append(v.message()).append('|');
        return sb.toString();
    }

    @Test
    void unProgramaLargoDentroDelSubconjuntoPasaSinQuejas() {
        String code = String.join("\n",
                "local function fact(n)",
                "  if n <= 1 then return 1 end",
                "  return n * fact(n - 1)",
                "end",
                "local t = {}",
                "for i = 1, 5 do t[#t + 1] = fact(i) end",
                "for k, v in pairs({a = 1, b = 2}) do print(k, v) end",
                "for i, v in ipairs(t) do print(i, v) end",
                "local s = \"hola\"",
                "print(s:upper(), #s, s .. \"!\")",
                "local x, y = 1, 2",
                "while x < 10 do x = x + y; if x > 7 then break end end",
                "repeat local z = x; x = x - 1 until z < 5",
                "local obj = { n = 0 }",
                "function obj.inc(o) o.n = o.n + 1 return o.n end",
                "print(obj:inc(), obj.inc(obj), x < y, x <= y)",
                "local f = function(a, b) return a + b, a - b end",
                "print(f(3, 1))");
        assertEquals("", texts(check(code)));
    }

    @Test
    void gotoSeRechaza() {
        assertEquals("2:goto no está soportado en el visualizador|", texts(check("local x = 1\ngoto fin")));
    }

    @Test
    void etiquetaSeRechaza() {
        assertEquals("3:las etiquetas (::nombre::) no están soportadas en el visualizador|",
                texts(check("local x = 1\nlocal y = 2\n::fin::")));
    }

    @Test
    void constYClose() {
        assertEquals("1:<const> no está soportado en el visualizador|", texts(check("local x <const> = 1")));
        assertEquals("2:<close> no está soportado en el visualizador|", texts(check("local a = 1\nlocal f <close> = nil")));
    }

    @Test
    void varargsEnUnaExpresion() {
        assertEquals("1:... (varargs) no está soportado en el visualizador|", texts(check("local t = {...}")));
    }

    @Test
    void varargsEnLosParametros() {
        String r = texts(check("\n\nfunction f(a, ...)\n  return a\nend"));
        assertEquals("3:... (varargs) no está soportado en el visualizador|", r);
    }

    @Test
    void definicionDeMetodoConDosPuntos() {
        assertEquals("2:definir métodos con ':' no está soportado en el visualizador|",
                texts(check("local t = {}\nfunction t:m() end")));
    }

    @Test
    void llamarAUnMetodoConDosPuntosSiEstaPermitido() {
        assertEquals("", texts(check("local s = \"a\"\nprint(s:upper())")));
    }

    @Test
    void reportaTodasEnOrdenDeLinea() {
        String code = "local a <const> = 1\nlocal t = {}\nfunction t:m(...) end\ngoto fin\n::fin::";
        List<SubsetValidator.Violation> vs = check(code);
        assertEquals(5, vs.size(), texts(vs));
        assertTrue(vs.get(0).line() == 1 && vs.get(1).line() == 3 && vs.get(2).line() == 3
                && vs.get(3).line() == 4 && vs.get(4).line() == 5, texts(vs));
    }

    @Test
    void encuentraLasConstruccionesDentroDeFuncionesYBloquesAnidados() {
        String code = "local function f()\n  while true do\n    if x then\n      goto salir\n    end\n  end\nend";
        assertEquals("4:goto no está soportado en el visualizador|", texts(check(code)));
    }
}
