#!/usr/bin/env bash
# Envoltorio de Maven para correr las pruebas.
#
# Uso: ./run_unit_tests.sh [-c CASO] [-o DUEÑO]
#   (sin opciones)  todas las pruebas: unitarias, API, casos completos y secciones
#   -c 03           solo el caso 03 (completo y sus secciones)
#   -o B            solo las secciones cuyo dueño incluye a B (sin casos completos)
# Equivale a: mvn test -Dtest=LuaTestCasesTest -Dlua.case=03
set -euo pipefail
cd "$(dirname "$0")"

props=()
while getopts "c:o:" opt; do
  case $opt in
    c) props+=("-Dlua.case=$OPTARG") ;;
    o) props+=("-Dlua.owner=$OPTARG") ;;
    *) sed -n '5,8p' "$0" >&2; exit 2 ;;
  esac
done

# -c y -o solo filtran los casos y secciones: con un filtro se corre solo esa clase.
if [ ${#props[@]} -gt 0 ]; then
  exec mvn -B test -Dtest=LuaTestCasesTest "${props[@]}"
fi
exec mvn -B test
