package lua.trace;

import java.nio.charset.StandardCharsets;

/**
 * El intérprete trata cada char como un byte (ISO-8859-1, CLAUDE.md §2), mientras que el texto
 * entra y sale en UTF-8. Estas funciones traducen entre las dos representaciones.
 */
final class Bytes {
    private Bytes() {}

    /** Texto (UTF-8) a la cadena de bytes que entiende el intérprete. */
    static String fromText(String text) {
        return new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);
    }

    /** Cadena de bytes del intérprete a texto (UTF-8). */
    static String toText(String bytes) {
        return new String(bytes.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }
}
