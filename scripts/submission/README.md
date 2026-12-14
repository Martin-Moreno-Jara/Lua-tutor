# Lua Tutor

Visualizador de la ejecución de programas en Lua, paso a paso, al estilo de Python Tutor.
Se escribe un programa (subconjunto de Lua 5.4), se ejecuta y se recorre hacia adelante, hacia
atrás o con reproducción automática. En cada paso se ve la línea actual, la pila de llamadas con
sus variables, las globales, las tablas (heap) y la salida de consola.

## Autores

- Martin Moreno Jara - <mamorenoj@unal.edu.co>
- Camilo Londoño Moreno - <calondonom@unal.edu.co>
- Juan David Ardila Diaz - <juardilad@unal.edu.co>

## Estructura del proyecto

```
gramatica/    Gramática de ANTLR 4: LuaLexer.g4 y LuaParser.g4 (Maven las toma de
              backend/src/main/antlr4/lua/interp/).
backend/      Intérprete en Java 17 (ANTLR + Visitor), generador de trazas y API REST con
              Spring Boot. Incluye sus pruebas (src/test, tests/, test_cases/).
frontend/     Interfaz web con React, Vite y TypeScript, y sus pruebas.
shared/       Trazas de ejemplo que usan las pruebas de ambos lados (fixtures/) y los ejemplos
              de la aplicación (examples/).
ejemplos/     Ejemplos de uso: entrada (.lua) y salida (.salida.txt y .traza.json).
presentacion/ Presentación del proyecto, en HTML (abrir en el navegador) y en PDF.
Dockerfile, docker-compose.yaml   Arranque en un comando.
```

Flujo de la aplicación:

```
código Lua ──► ANTLR (parser) ──► Visitor (Evaluator) ──► traza JSON ──► React
              gramática Lua 5.4    intérprete en Java     lista de pasos   solo la navega
```

El backend ejecuta el programa y devuelve la traza completa (una foto del estado por paso) en
`POST /api/trace`; el frontend solo navega esa lista de pasos.

## Requisitos

- Opción A: Docker con Docker Compose.
- Opción B: JDK 17, Maven 3.9+ y Node.js 22 con npm.

## Compilación y ejecución

### Opción A: aplicación contenerizada

Desde la raíz del proyecto:

```
docker compose up --build
```

Cuando termine de construir, abrir http://localhost:3000

Si el puerto 3000 está ocupado: `WEB_PORT=4000 docker compose up --build`.
Para apagarlo: `Ctrl+C` y luego `docker compose down`.

### Opción B: ejecución local

En dos terminales.

Backend (http://localhost:8080). Maven genera el parser a partir de las gramáticas `.g4` y compila:

```
cd backend
mvn spring-boot:run
```

Frontend (http://localhost:5173). Vite reenvía `/api` al backend:

```
cd frontend
npm install
npm run dev
```

Abrir http://localhost:5173

### Pruebas (opcional)

```
cd backend  && mvn test     # unitarias, API, trazas y comparación con salidas de lua5.4
cd frontend && npm test     # lógica y componentes
```

## Uso

1. Escribir un programa Lua en el editor, o elegir uno en "Cargar un ejemplo…".
2. Pulsar "Ejecutar". Se muestra la ejecución paso a paso.
3. Navegar con Anterior / Siguiente, con el control deslizante, o con Reproducir (se puede
   elegir la velocidad).
4. Pulsar "Editar" para volver al editor.

Si el programa tiene un error de sintaxis o usa algo fuera del subconjunto, no se ejecuta y se
indica la línea. Si falla durante la ejecución, se puede recorrer hasta la línea del error.

**Subconjunto soportado:** nil, booleanos, números (enteros y flotantes), strings, tablas y
funciones; `if`, `while`, `repeat`, `for` numérico y `for … in` con `ipairs`/`pairs`; funciones
con recursión y retorno múltiple; `print`, `type`, `tostring`, `tonumber`, `ipairs`, `pairs`,
`table.insert`, `table.remove`, `string.len/sub/upper/lower/rep/format` y
`math.floor/ceil/abs/max/min/sqrt/random/pi/huge`.

**No soportado:** metatablas, corrutinas, `goto`, módulos, E/S, `load`, `pcall`/`error` y varargs.

**Límites:** 1000 pasos por ejecución y 200 llamadas apiladas.

## Ejemplos de uso

Cada ejemplo de `ejemplos/` tiene tres archivos con el mismo nombre:

- `factorial.lua`: entrada, un programa Lua.
- `factorial.salida.txt`: salida, lo que imprime o el error que muestra la aplicación.
- `factorial.traza.json`: salida completa, la traza que devuelve `POST /api/trace`.

Ejemplos: `factorial` (recursión), `bubble-sort` (tablas), `min-max` (retorno múltiple), `pairs`
(recorrer una tabla), `runtime-error` (error de ejecución) y `unsupported` (construcción no
soportada).

También se puede consultar la API directamente, con el backend en marcha:

```
curl -X POST http://localhost:8080/api/trace -H 'Content-Type: application/json' \
     -d '{"code":"print(1+1)"}'
```

Más casos de entrada y salida esperada del intérprete: `backend/test_cases/` (`NN.in` y
`NN.expected`) y `backend/tests/` (secciones y librería estándar, con salidas generadas por lua5.4).
