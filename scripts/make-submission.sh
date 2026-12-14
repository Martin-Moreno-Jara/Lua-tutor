#!/usr/bin/env bash
# Crea el entregable de la asignación: entrega/LuaTutor_<usuarios>.zip
#
# Contenido (solo lo que pide la asignación):
#   1. Gramática de ANTLR (.g4)        -> gramatica/ (y también dentro de backend/, donde la usa Maven)
#   2. Código fuente de la aplicación  -> backend/, frontend/, shared/, Dockerfile y docker-compose
#   3. Ejemplos de uso (entrada/salida) -> ejemplos/
#   4. README.txt                      -> scripts/submission/README.txt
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

if [ -n "$(git status --porcelain)" ]; then
  echo "Aviso: hay cambios sin commit (los archivos nuevos sin versionar no entran):" >&2
  git status --short >&2
fi

# Rutas versionadas que NO van en el entregable.
EXCLUDE='(^\.github/|^docs/|^scripts/|^backlog\.md$|^render\.yaml$|\.md$|/\.antlr/|(^|/)\.gitignore$|(^|/)\.gitattributes$)'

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

# 4. README.txt
cp scripts/submission/README.txt "$STAGE/README.txt"

(cd "$OUT" && zip -qr "$NAME.zip" "$NAME")

# Comprobaciones: lo requerido está y lo de planeación no.
LIST="$(unzip -Z1 "$ZIP")"
fail=0
for need in "$NAME/README.txt" "$NAME/gramatica/LuaLexer.g4" "$NAME/gramatica/LuaParser.g4" \
            "$NAME/backend/pom.xml" "$NAME/frontend/package.json" "$NAME/ejemplos/factorial.lua" \
            "$NAME/ejemplos/factorial.salida.txt"; do
  grep -qxF "$need" <<<"$LIST" || { echo "Falta en el zip: $need" >&2; fail=1; }
done
if bad="$(grep -E '\.md$|/docs/|backlog|\.github|/scripts/|node_modules|/target/' <<<"$LIST")" && [ -n "$bad" ]; then
  echo "Sobran en el zip:" >&2; echo "$bad" >&2; fail=1
fi
[ $fail -eq 0 ] || exit 1

echo "Entregable listo: $ZIP ($(du -h "$ZIP" | cut -f1), $(grep -vc '/$' <<<"$LIST") archivos)"
