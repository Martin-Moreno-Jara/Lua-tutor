#!/usr/bin/env python3
"""Genera la salida de cada ejemplo de shared/examples ejecutándolo en el backend.

Uso (con el backend corriendo, p. ej. `cd backend && mvn spring-boot:run`):
    python3 scripts/gen_example_outputs.py [URL_BASE]      # por defecto http://localhost:8080

Por cada <id>.lua escribe junto a él:
    <id>.salida.txt   lo que muestra la consola de la app (y el error, si lo hay)
    <id>.traza.json   la traza completa que devuelve POST /api/trace
"""
import json
import sys
import urllib.request
from pathlib import Path

base = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
examples = Path(__file__).resolve().parent.parent / "shared" / "examples"

for entry in json.loads((examples / "examples.json").read_text(encoding="utf-8")):
    code = (examples / f"{entry['id']}.lua").read_text(encoding="utf-8")
    req = urllib.request.Request(
        f"{base}/api/trace",
        data=json.dumps({"code": code}).encode("utf-8"),
        headers={"Content-Type": "application/json"},
    )
    trace = json.load(urllib.request.urlopen(req))
    if trace["status"] != entry["status"]:
        sys.exit(f"{entry['id']}: se esperaba {entry['status']} y llegó {trace['status']}")

    out = trace["steps"][-1]["stdout"] if trace["steps"] else ""
    if trace["status"] == "unsupported":
        out = "".join(f"Construcción no soportada (línea {e['line']}): {e['message']}\n"
                      for e in trace.get("errors") or [trace["error"]])
    elif trace["error"]:
        out += f"Error en la línea {trace['error']['line']}: {trace['error']['message']}\n"

    (examples / f"{entry['id']}.salida.txt").write_text(out, encoding="utf-8")
    (examples / f"{entry['id']}.traza.json").write_text(
        json.dumps(trace, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{entry['id']}: {trace['status']}, {len(trace['steps'])} pasos")
