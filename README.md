# Visualizador de Lua paso a paso

Una herramienta web al estilo de [Python Tutor](https://pythontutor.com) para Lua. Escribes un
programa en un subconjunto de Lua 5.4, lo ejecutas y lo recorres paso a paso, viendo en cada paso
la línea actual, la pila de llamadas con sus variables, las globales, las tablas del heap y la
salida de consola. Los errores de sintaxis y de ejecución se reportan con su línea.

El intérprete está escrito en Java con ANTLR 4 y un Visitor. El backend (Spring Boot) ejecuta el
programa y devuelve la traza completa; el frontend (React) solo la navega.

## Cómo correrlo

### Con Docker (un comando)

Hace falta [Docker](https://docs.docker.com/get-docker/) con Compose. Desde la raíz del repo:

```bash
docker compose up --build
```

Cuando termine de construir, abre <http://localhost:3000>. Si ese puerto está ocupado:

```bash
WEB_PORT=4000 docker compose up --build
```

Para apagarlo: `Ctrl+C` y luego `docker compose down`.

### Sin Docker

Hace falta JDK 17, Maven y Node 22. En dos terminales:

```bash
# Backend (http://localhost:8080)
cd backend
mvn spring-boot:run
```

```bash
# Frontend (http://localhost:5173); Vite reenvía /api al backend
cd frontend
npm install
npm run dev
```

Abre <http://localhost:5173>.

## Despliegue en Render (un solo servicio)

El `Dockerfile` de la raíz construye el frontend, lo empaqueta dentro del jar de Spring Boot y
sirve página y API desde el mismo proceso (sin nginx ni CORS). `render.yaml` describe el servicio.

1. En Render: **New → Blueprint** y elige este repositorio (o **New → Web Service**, entorno Docker,
   Dockerfile `./Dockerfile`, contexto `.`). Health check: `/api/health`.
2. Espera el build (varios minutos) y abre la URL pública `https://<nombre>.onrender.com`.

En el plan gratuito el servicio se duerme tras ~15 min sin tráfico y tarda cerca de un minuto en
despertar: ábrelo y ejecuta un ejemplo antes de la demo. Para probar la imagen en local:

```bash
docker build -t lua-tutor . && docker run --rm -p 8080:8080 lua-tutor
```

## Pruebas

```bash
cd backend && mvn test      # unitarias, API, trazas y comparación con lua5.4
cd frontend && npm test     # lógica y componentes
```

El CI (`.github/workflows/ci.yml`) corre ambas en cada push. Las pruebas del backend comparan la
salida del intérprete con salidas de `lua5.4` ya guardadas en el repo; solo hace falta tener
`lua5.4` instalado para regenerarlas (`backend/tests/gen_sections.py`, `backend/tests/gen_stdlib.py`).

## Qué soporta

- **Tipos:** nil, boolean, número (entero y flotante), string, tabla y función.
- **Control:** `if`/`elseif`/`else`, `while`, `repeat … until`, `for` numérico, `for … in ipairs/pairs`
  y `break`.
- **Funciones:** del usuario, con recursión y múltiples valores de retorno.
- **Librería:** `print`, `type`, `tostring`, `tonumber`, `ipairs`, `pairs`, `table.insert`,
  `table.remove`, `string.len/sub/upper/lower/rep/format` y `math.floor/ceil/abs/max/min/sqrt/random/pi/huge`.
- **Fuera:** metatablas, corrutinas, `goto`, `<const>`/`<close>`, módulos, E/S, `load`,
  `pcall`/`error` y varargs `...`. Usar una construcción así da `unsupported` (sintaxis) o un error
  "no está soportado en el visualizador" (funciones).
- **Límites:** 1000 pasos por ejecución (también ataja los bucles infinitos) y 200 llamadas apiladas.

## Estructura

| Carpeta | Contenido |
|---|---|
| `backend/` | Intérprete (`lua.interp`), trazas (`lua.trace`) y API (`lua.web`), con Spring Boot 3 y Java 17. |
| `frontend/` | Interfaz con React, Vite y Vitest. |
| `shared/fixtures/` | Trazas de ejemplo (`*.json`) con su programa (`*.lua`): las usan los dos lados como contrato. |
| `docs/trace-format.md` | Formato de la traza que devuelve `POST /api/trace`. |
| `backlog.md` | Plan de trabajo por slices. |
