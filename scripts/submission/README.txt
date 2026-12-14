LUA TUTOR
=========

Visualizador de la ejecucion de programas en Lua, paso a paso, al estilo de Python Tutor.
Se escribe un programa (subconjunto de Lua 5.4), se ejecuta y se recorre hacia adelante, hacia
atras o con reproduccion automatica. En cada paso se ve la linea actual, la pila de llamadas con
sus variables, las globales, las tablas (heap) y la salida de consola.

Autores (usuarios): mamorenoj, juardilad, calondonom


1. CONTENIDO DEL ENTREGABLE
---------------------------
  gramatica/     Gramatica de ANTLR 4: LuaLexer.g4 y LuaParser.g4 (copia de
                 backend/src/main/antlr4/lua/interp/, de donde las toma Maven).
  backend/       Codigo fuente del backend: interprete en Java 17 (ANTLR + Visitor), generador
                 de trazas y API REST con Spring Boot. Incluye sus pruebas (src/test, tests/,
                 test_cases/).
  frontend/      Codigo fuente de la interfaz web (React + Vite + TypeScript) y sus pruebas.
  shared/        Trazas de ejemplo usadas por las pruebas de ambos lados (fixtures/) y los
                 ejemplos de la aplicacion (examples/).
  ejemplos/      Ejemplos de uso: entradas (.lua) y salidas (.salida.txt = lo que muestra la
                 consola de la app; .traza.json = respuesta completa de la API).
  Dockerfile, docker-compose.yaml   Arranque en un comando.
  README.txt     Este archivo.


2. REQUISITOS
-------------
Opcion A (recomendada): Docker con Docker Compose.
Opcion B: JDK 17, Maven 3.9+ y Node.js 22 con npm.


3. COMPILACION Y EJECUCION
--------------------------
Opcion A - con Docker (desde la raiz de este directorio):

    docker compose up --build

Cuando termine de construir, abrir http://localhost:3000
Si el puerto 3000 esta ocupado:   WEB_PORT=4000 docker compose up --build
Para apagarlo: Ctrl+C y luego   docker compose down

Opcion B - sin Docker, en dos terminales:

    # Terminal 1: backend en http://localhost:8080
    # (Maven genera el parser a partir de las gramaticas .g4 y compila)
    cd backend
    mvn spring-boot:run

    # Terminal 2: frontend en http://localhost:5173 (Vite reenvia /api al backend)
    cd frontend
    npm install
    npm run dev

Abrir http://localhost:5173

Pruebas (opcional):

    cd backend  && mvn test      # unitarias, API, trazas y comparacion con salidas de lua5.4
    cd frontend && npm test      # logica y componentes


4. USO
------
1. Escribir un programa Lua en el editor, o elegir uno en "Cargar un ejemplo...".
2. Pulsar "Ejecutar". Se muestra la ejecucion paso a paso.
3. Navegar con Anterior / Siguiente, con el control deslizante, o con Reproducir (se puede
   elegir la velocidad).
4. Pulsar "Editar" para volver al editor.

Si el programa tiene un error de sintaxis o usa algo fuera del subconjunto, no se ejecuta y se
indica la linea. Si falla durante la ejecucion, se puede recorrer hasta la linea del error.

Subconjunto soportado: nil, booleanos, numeros (enteros y flotantes), strings, tablas y funciones;
if/while/repeat/for numerico/for-in con ipairs y pairs; funciones con recursion y retorno
multiple; print, type, tostring, tonumber, ipairs, pairs, table.insert, table.remove,
string.len/sub/upper/lower/rep/format y math.floor/ceil/abs/max/min/sqrt/random/pi/huge.
No soportado en el visualizador: metatablas, corrutinas, goto, modulos, E/S, load, pcall/error y
varargs. Limites: 1000 pasos por ejecucion y 200 llamadas apiladas.


5. EJEMPLOS DE USO
------------------
Carpeta ejemplos/. Cada ejemplo tiene tres archivos con el mismo nombre:

  factorial.lua           entrada: programa Lua
  factorial.salida.txt    salida: lo que imprime / el error que muestra la app
  factorial.traza.json    salida completa: traza que devuelve POST /api/trace

Ejemplos: factorial (recursion), bubble-sort (tablas), min-max (retorno multiple), pairs
(recorrer una tabla), runtime-error (error de ejecucion) y unsupported (construccion no soportada).

Tambien se puede consultar la API directamente con el backend en marcha:

    curl -X POST http://localhost:8080/api/trace -H 'Content-Type: application/json' \
         -d '{"code":"print(1+1)"}'

Otros casos de entrada y salida esperada del interprete: backend/test_cases/ (NN.in / NN.expected)
y backend/tests/ (secciones y libreria estandar, con salidas generadas por lua5.4).
