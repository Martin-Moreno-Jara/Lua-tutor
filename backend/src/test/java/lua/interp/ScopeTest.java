package lua.interp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Scope.visible(): las locales que ve el código en un punto, en orden de declaración. */
class ScopeTest {

    /** "nombre=valor" de cada variable visible, en orden. */
    private static List<String> visible(Scope s) {
        List<String> out = new java.util.ArrayList<String>();
        for (Map.Entry<String, LuaValue> e : s.visible().entrySet()) {
            out.add(e.getKey() + "=" + Ops.tostring(e.getValue()));
        }
        return out;
    }

    @Test
    void devuelveLasVariablesEnOrdenDeDeclaracion() {
        Scope s = new Scope(null);
        s.declare("b", LuaValue.of(2L));
        s.declare("a", LuaValue.of(1L));
        assertEquals(Arrays.asList("b=2", "a=1"), visible(s));
    }

    @Test
    void lasDeScopesInterioresVanDespuesDeLasExteriores() {
        Scope outer = new Scope(null);
        outer.declare("a", LuaValue.of(1L));
        Scope inner = new Scope(outer);
        inner.declare("b", LuaValue.of(2L));
        assertEquals(Arrays.asList("a=1", "b=2"), visible(inner));
        assertEquals(Arrays.asList("a=1"), visible(outer));
    }

    @Test
    void conShadowingSoloSeVeLaMasInterna() {
        Scope outer = new Scope(null);
        outer.declare("x", LuaValue.of(1L));
        outer.declare("y", LuaValue.of(2L));
        Scope inner = new Scope(outer);
        inner.declare("x", LuaValue.of(3L));
        assertEquals(Arrays.asList("y=2", "x=3"), visible(inner));
    }

    @Test
    void redeclararEnElMismoScopeEsUnaVariableNuevaAlFinal() {
        Scope s = new Scope(null);
        s.declare("x", LuaValue.of(1L));
        s.declare("y", LuaValue.of(2L));
        s.declare("x", LuaValue.of(3L));      // local x = 3: otra variable, declarada después de y
        assertEquals(Arrays.asList("y=2", "x=3"), visible(s));
    }

    @Test
    void reflejaLasAsignacionesPosteriores() {
        Scope s = new Scope(null);
        Scope.Cell c = s.declare("x", LuaValue.of(1L));
        c.value = LuaValue.of(5L);
        LinkedHashMap<String, LuaValue> v = s.visible();
        assertEquals("5", Ops.tostring(v.get("x")));
    }
}
