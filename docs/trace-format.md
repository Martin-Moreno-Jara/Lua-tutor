# Formato de la traza

Contrato entre el backend (que ejecuta el programa y registra los pasos) y el
frontend (que solo navega los pasos). Cambiarlo requiere un PR que actualice
este documento y las fixtures de `shared/fixtures/`.

## Endpoint

`POST /api/trace` con cuerpo `{ "code": "<programa Lua>" }`. Responde siempre
HTTP 200 con el objeto de traza, incluso si el programa falla: el fallo del
programa es un resultado, no un error del servidor. Un 4xx/5xx significa que
falló la petición misma (cuerpo inválido, servidor caído).

## Objeto de traza

```jsonc
{
  "status": "ok",          // ver "Estados"
  "error":  null,          // o { "line": 5, "message": "..." }; null si status = "ok"
  "steps":  [ /* Step */ ] // ver "Pasos"
}
```

### Estados

| `status` | Significa | `error` | `steps` |
|---|---|---|---|
| `ok` | El programa terminó. | `null` | completos; el último es `end`. |
| `runtime_error` | Falló al ejecutar. | `{line, message}` | hasta el fallo; el último es `error`. |
| `step_limit` | Superó 1000 pasos (posible bucle infinito). | `{line, message}` | exactamente 1000: 999 pasos normales y el `error` al final. |
| `syntax_error` | No se pudo parsear. | `{line, message}` | `[]` |
| `unsupported` | Usa construcciones fuera del subconjunto. | `{line, message}` (la primera) | `[]` |

`message` es texto listo para mostrar al usuario. Los de `syntax_error`,
`step_limit` y la recursión infinita están en español. Los de `runtime_error`
vienen tal cual del intérprete (en inglés, como los de Lua) y no llevan el
prefijo `main:línea:`, porque la línea va aparte en `error.line`. Para
`unsupported` nombra la construcción (por ejemplo `goto no está soportado en el visualizador`).

Una **recursión infinita** es un `runtime_error` con el mensaje `stack overflow`:
el intérprete corta al pasar de 200 frames apilados (sin contar `main`), antes de
que el límite de pasos la convierta en un `step_limit`.

En `unsupported` la traza trae además `errors`: la lista de **todas** las
construcciones fuera del subconjunto, en orden de línea (`error` es la primera).
Son `goto`, las etiquetas `::x::`, `<const>`, `<close>`, los varargs `...` y la
definición de métodos con `:` (llamar a un método con `obj:m()` sí está permitido).
Se rechazan antes de ejecutar nada. En los demás estados `errors` no aparece.
Un error de sintaxis tiene prioridad sobre `unsupported`.

## Librería del subconjunto

El programa corre con una tabla de globales reducida (`VisualizerLib`): `print`, `type`,
`tostring`, `tonumber`, `ipairs`, `pairs`, `table.insert`, `table.remove`,
`string.len/sub/upper/lower/rep/format` (con `%d`, `%s`, `%f`, `%.Nf` y `%%`; también como
métodos, `s:upper()`) y `math.floor/ceil/abs/max/min/sqrt/random/pi/huge`. `math.random` usa
una semilla fija, así que la misma ejecución da siempre la misma traza.

Cualquier otra función de la librería estándar (`setmetatable`, `pcall`, `error`,
`coroutine.create`, `table.sort`, `string.gsub`, `io.write`…) existe pero al llamarla da un
`runtime_error` con el mensaje `'nombre' no está soportado en el visualizador`, en la línea de la
llamada. `error` y `pcall` están fuera, así que un `runtime_error` siempre viene del propio
intérprete (operar con `nil`, indexar un valor que no es tabla, argumentos inválidos…).

## Pasos

Un paso es una **foto completa del estado justo antes de ejecutar** lo que
indica `line`, como en Python Tutor. El frontend no necesita el paso anterior
para dibujar el actual.

```jsonc
{
  "line":   3,                 // línea (desde 1) resaltada; null solo en "end"
  "event":  "line",            // "line" | "call" | "return" | "error" | "end"
  "stack":  [ /* Frame */ ],   // de abajo (main) hacia arriba (frame actual)
  "globals": [ /* Variable */ ],
  "heap":   { "1": /* Tabla */ },
  "stdout": "hola\n"           // todo lo impreso ANTES de este paso, acumulado
}
```

### Eventos

| `event` | Cuándo se genera | `line` |
|---|---|---|
| `line` | Antes de cada sentencia. También antes de cada evaluación de la condición de un `while` (incluida la última, la falsa), antes de cada `until` de un `repeat` (ve las locales del cuerpo) y en la cabecera de cada vuelta de un `for` (con su variable ya visible), más un paso de cabecera final, ya sin la variable, cuando el `for` termina. Un `break` sale sin ese paso final. | la línea de esa sentencia (la del `until` para el `repeat`) |
| `call` | Al entrar a una función del usuario. El frame nuevo ya está en la pila, con sus parámetros. | la línea donde se define la función |
| `return` | Al salir de una función del usuario. El frame que sale sigue en la pila, con `returnValues`; desaparece en el paso siguiente. | la línea del `return` |
| `error` | Último paso de un `runtime_error` o `step_limit`. | la línea que falló |
| `end` | Último paso de un `ok`: muestra el estado final (globales y salida finales). | `null` |

Las funciones nativas (`print`, `table.insert`, `math.floor`…) no generan
`call` ni `return` ni frame.

### Frame

```jsonc
{
  "name":   "fact",                          // "main" para el chunk; la expresión llamada ("fact", "t.f", "obj:m"); "función anónima" si no es un nombre
  "line":   5,                               // línea en la que está detenido ese frame
  "locals": [ { "name": "n", "value": V } ],  // orden de declaración; con shadowing, solo la visible
  "returnValues": [ V ]                      // SOLO en el frame que sale en un paso "return"
}
```

Cada frame lista solo sus propias locales (parámetros y declaradas dentro), no las
variables de afuera que captura. Los frames que no son el actual muestran la línea de su llamada pendiente. Las
locales a nivel de chunk (`local t = {}` en el programa) son locales de `main`.

### Variable

`{ "name": "x", "value": V }`. `globals` lista solo las globales creadas (o
cambiadas, como `print = 5`) por el programa, en orden de creación; no incluye `print`,
`math`, etc. mientras el programa no las toque. Una global que vuelve a `nil` desaparece.

### Valor (V)

| Caso | JSON |
|---|---|
| nil | `{ "type": "nil" }` |
| boolean | `{ "type": "boolean", "value": true }` |
| entero | `{ "type": "integer", "value": 3 }` |
| flotante | `{ "type": "float", "repr": "3.0" }` — `repr` es el texto como lo imprime Lua (`1.5`, `3.0`, `inf`, `nan`) |
| string | `{ "type": "string", "value": "hola" }` — sin comillas añadidas |
| tabla | `{ "type": "table", "ref": 1 }` — referencia a `heap["1"]` |
| función | `{ "type": "function", "name": "fact", "line": 1 }` — `name` es el nombre con que se definió (`fact`, `t.f`, `obj:m`), `"anónima"` para `function() … end`; las funciones de la librería son `{ "type": "function", "name": "nativa" }`, sin `line` |

Los enteros y flotantes se distinguen siempre (`10` frente a `10.0`).

### Heap

`heap` es un objeto cuyas claves son los ids (como string) de las tablas
alcanzables desde alguna variable visible:

```jsonc
"heap": {
  "1": { "type": "table", "entries": [ { "key": V, "value": V } ] }
}
```

- El id es **estable durante toda la traza**: la tabla conserva su id en todos
  los pasos. Los ids se asignan 1, 2, 3… en el orden en que la traza ve las
  tablas por primera vez.
- `entries`: primero la parte array (claves 1, 2, 3… en orden) y después el
  resto en orden de inserción.
- Una tabla dentro de otra se representa con su `ref` y también aparece en el
  heap. Las referencias circulares son válidas.
- Una tabla que deja de ser alcanzable desaparece del heap en ese paso.

## Reglas generales

- `steps` tiene como máximo 1000 elementos, contando el último (`end` o `error`). Un
  programa `ok` puede tener hasta 999 pasos de ejecución más el `end`.
- Todas las líneas son enteros desde 1, relativas al código enviado.
- Los campos nunca faltan: listas vacías son `[]` y el heap vacío es `{}`.
  La única excepción es `returnValues`, que solo existe en el frame que sale.

## Fixtures

`shared/fixtures/<nombre>.lua` es el programa y `<nombre>.json` la traza
exacta que debe producir. Ambos lados las usan; ver `backlog.md` §4.

| Fixture | Cubre |
|---|---|
| `hello` | `print`, globales, evento `end`, `stdout` acumulado. |
| `fact` | `call`/`return`, pila de 4 frames, valores de retorno, función como valor global. |
| `error` | `runtime_error`: pasos conservados y último paso `event: "error"` con la línea y el mensaje. |
| `table` | tabla en el heap, `table.insert`, claves enteras y string, dos variables con la misma `ref`. |
