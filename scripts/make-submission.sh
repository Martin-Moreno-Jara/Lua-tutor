#!/usr/bin/env bash
# Crea el entregable de la asignación: entrega/LuaTutor_<usuarios>.zip
#
# Contenido (solo lo que pide la asignación):
#   1. Gramática de ANTLR (.g4)        -> gramatica/ (y también dentro de backend/, donde la usa Maven)
#   2. Código fuente de la aplicación  -> backend/, frontend/, shared/, Dockerfile y docker-compose
#   3. Ejemplos de uso (entrada/salida) -> ejemplos/
#   4. README.txt (y README.md)        -> se generan desde scripts/submission/README.md
#   5. Presentación (HTML y PDF)       -> presentacion/presentacion_<nombre del zip>.{html,pdf},
#                                         desde docs/presentacion.html (el PDF lo imprime Chrome)
# Se deja fuera lo de trabajo y planeación: backlog, docs/, CI, scripts/ y todos los .md.
#
# Uso: ./scripts/make-submission.sh
# Toma los archivos versionados (git ls-files) tal como están en el árbol de trabajo:
# lo que no esté en git no entra, y se avisa si hay cambios sin commit.
set -euo pipefail
cd "$(dirname "$0")/.."

PROJECT="LuaTutor"
USERS=(mamorenoj juardilad calondonom)
NAME="${PROJECT}_$(IFS=_; echo "${USERS[*]}")"
OUT="entrega"
STAGE="$OUT/$NAME"
ZIP="$OUT/$NAME.zip"

command -v zip >/dev/null || { echo "Falta el comando 'zip'" >&2; exit 1; }

# Navegador para imprimir la presentación a PDF.
CHROME=""
for c in google-chrome google-chrome-stable chromium chromium-browser; do
  if command -v "$c" >/dev/null; then CHROME="$c"; break; fi
done
[ -n "$CHROME" ] || { echo "Falta Chrome o Chromium para generar el PDF de la presentación" >&2; exit 1; }

PRES_SRC="docs/presentacion.html"
PRES="presentacion_$NAME"
[ -f "$PRES_SRC" ] || { echo "Falta $PRES_SRC" >&2; exit 1; }

if [ -n "$(git status --porcelain)" ]; then
  echo "Aviso: hay cambios sin commit (los archivos nuevos sin versionar no entran):" >&2
  git status --short >&2
fi

# Rutas versionadas que NO van en el entregable.
EXCLUDE='(^\.github/|^docs/|^scripts/|^backlog\.md$|^render\.yaml$|\.md$|/\.antlr/|(^|/)\.gitignore$|(^|/)\.gitattributes$)'

# Markdown -> texto plano: títulos subrayados, sin comillas invertidas, negritas ni cercas de código
# (el código se indenta 4 espacios), y correos sin <>.
md_to_txt() {
  awk '
    /^```/ { fence = !fence; next }
    fence  { print (length($0) ? "    " $0 : ""); next }
    /^# /  { t = toupper(substr($0, 3)); print t; line = t; gsub(/./, "=", line); print line; next }
    /^## / { t = substr($0, 4); print t; line = t; gsub(/./, "-", line); print line; next }
    /^### / { print substr($0, 5) ":"; next }
    { print }
  ' "$1" | sed -e 's/`//g' -e 's/\*\*//g' -e 's/<\([^>]*@[^>]*\)>/\1/'
}

rm -rf "$STAGE" "$ZIP"
mkdir -p "$STAGE"

# 2. Código fuente (incluye las gramáticas dentro de backend/src/main/antlr4).
git ls-files -z | grep -zvE "$EXCLUDE" | tar --null -T - -cf - | tar -xf - -C "$STAGE"

# 1. Gramática a la vista, en la raíz.
mkdir -p "$STAGE/gramatica"
cp backend/src/main/antlr4/lua/interp/*.g4 "$STAGE/gramatica/"

# 3. Ejemplos de uso: entradas (.lua) y salidas (.salida.txt, .traza.json).
mkdir -p "$STAGE/ejemplos"
cp shared/examples/*.lua shared/examples/*.salida.txt shared/examples/*.traza.json "$STAGE/ejemplos/"

# 4. README.md y README.txt, ambos desde la misma fuente (scripts/submission/README.md).
cp scripts/submission/README.md "$STAGE/README.md"
md_to_txt scripts/submission/README.md > "$STAGE/README.txt"

# 5. Presentación: el mismo HTML y su PDF (una diapositiva 16:9 por página), en presentacion/.
mkdir -p "$STAGE/presentacion"
cp "$PRES_SRC" "$STAGE/presentacion/$PRES.html"
# El PDF necesita internet la primera vez (fuentes de Google). Chrome a veces tarda en cerrarse
# después de escribir el archivo, por eso el timeout y la comprobación posterior.
timeout 180 "$CHROME" --headless=new --disable-gpu --no-pdf-header-footer --virtual-time-budget=10000 \
  --print-to-pdf="$PWD/$STAGE/presentacion/$PRES.pdf" "file://$PWD/$PRES_SRC" >/dev/null 2>&1 || true
[ -s "$STAGE/presentacion/$PRES.pdf" ] || { echo "No se generó el PDF de la presentación" >&2; exit 1; }
PAGES="$(grep -c '<section class="slide' "$PRES_SRC")"
if command -v pdfinfo >/dev/null; then
  GOT="$(pdfinfo "$STAGE/presentacion/$PRES.pdf" | awk '/^Pages:/ {print $2}')"
  [ "$GOT" = "$PAGES" ] || { echo "El PDF tiene $GOT páginas y la presentación $PAGES diapositivas" >&2; exit 1; }
fi

(cd "$OUT" && zip -qr "$NAME.zip" "$NAME")

# Comprobaciones: lo requerido está y lo de planeación no.
LIST="$(unzip -Z1 "$ZIP")"
fail=0
for need in "$NAME/README.txt" "$NAME/README.md" "$NAME/gramatica/LuaLexer.g4" "$NAME/gramatica/LuaParser.g4" \
            "$NAME/backend/pom.xml" "$NAME/frontend/package.json" "$NAME/ejemplos/factorial.lua" \
            "$NAME/ejemplos/factorial.salida.txt" "$NAME/presentacion/$PRES.html" \
            "$NAME/presentacion/$PRES.pdf"; do
  grep -qxF "$need" <<<"$LIST" || { echo "Falta en el zip: $need" >&2; fail=1; }
done
if bad="$(grep -vxF "$NAME/README.md" <<<"$LIST" | grep -E '\.md$|/docs/|backlog|\.github|/scripts/|node_modules|/target/')" && [ -n "$bad" ]; then
  echo "Sobran en el zip:" >&2; echo "$bad" >&2; fail=1
fi
[ $fail -eq 0 ] || exit 1

echo "Entregable listo: $ZIP ($(du -h "$ZIP" | cut -f1), $(grep -vc '/$' <<<"$LIST") archivos)"
