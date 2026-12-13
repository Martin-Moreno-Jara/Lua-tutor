#!/usr/bin/env python3
"""Genera tests/stdlib/<nombre>.expected ejecutando lua5.4 real sobre cada tests/stdlib/<nombre>.lua.

Se ejecuta desde la raíz de backend/ (los mensajes de error llevan la ruta relativa, igual que
la prueba StdlibTest). Solo hace falta si se añade o cambia un programa. Requiere lua5.4.
"""
import glob
import os
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
for path in sorted(glob.glob("tests/stdlib/*.lua")):
    out = subprocess.run(["lua5.4", path], stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    with open(path[:-4] + ".expected", "wb") as f:
        f.write(out.stdout)
    print(path, "->", len(out.stdout), "bytes")
