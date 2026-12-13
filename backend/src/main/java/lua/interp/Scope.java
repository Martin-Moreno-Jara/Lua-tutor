package lua.interp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Scope {
    private final Scope parent;
    // LinkedHashMap: conserva el orden de declaración, que es el que muestra el visualizador.
    private final LinkedHashMap<String, Cell> symbolTable = new LinkedHashMap<String, Cell>();

    public Scope(Scope parent) { this.parent = parent; }

    public static class Cell { 
        public LuaValue value; 
        public Cell(LuaValue value){
            this.value = value;
        }

    }

    // Añadir una variable a la tabla de símbolos. Redeclarar un nombre en el mismo scope
    // ('local x = 1; local x = 2') crea otra variable: queda al final del orden.
    public Cell declare(String name, LuaValue v) {
        Cell c = new Cell(v);
        this.symbolTable.remove(name);
        this.symbolTable.put(name, c);
        return c;
     }

    // Buscar una variable en la tabla de símbolos, un scope a la vez
    public Cell lookup(String name) { 
        Scope curScope = this;
        Cell search;
        while (curScope !=null){
            search = curScope.symbolTable.get(name);
            if(search !=null){return search;}
            curScope = curScope.parent;
        }
        return null;

     }

    // Las locales que ve el código desde este scope: primero las de los scopes exteriores,
    // en orden de declaración. Con shadowing queda solo la más interna, en su posición.
    public LinkedHashMap<String, LuaValue> visible() {
        List<Scope> chain = new ArrayList<Scope>();
        for (Scope s = this; s != null; s = s.parent) chain.add(0, s);
        LinkedHashMap<String, LuaValue> out = new LinkedHashMap<String, LuaValue>();
        for (Scope s : chain) {
            for (Map.Entry<String, Cell> e : s.symbolTable.entrySet()) {
                out.remove(e.getKey());
                out.put(e.getKey(), e.getValue().value);
            }
        }
        return out;
    }

    // Como visible(), pero solo con los scopes desde root hacia adentro: las locales propias de
    // una llamada (parámetros y declaradas dentro), sin las variables de afuera que captura.
    public LinkedHashMap<String, LuaValue> visibleFrom(Scope root) {
        List<Scope> chain = new ArrayList<Scope>();
        for (Scope s = this; s != null; s = s.parent) {
            chain.add(0, s);
            if (s == root) break;
        }
        LinkedHashMap<String, LuaValue> out = new LinkedHashMap<String, LuaValue>();
        for (Scope s : chain) {
            for (Map.Entry<String, Cell> e : s.symbolTable.entrySet()) {
                out.remove(e.getKey());
                out.put(e.getKey(), e.getValue().value);
            }
        }
        return out;
    }
}
