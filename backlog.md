# Backlog: Visualizador paso a paso de Lua

> Plan de trabajo por slices verticales. Cada tarea es lo bastante pequeña para
> revisarla y aprobarla en un PR, y llega con sus pruebas escritas primero (TDD).
> Las casillas `- [ ]` sirven para llevar el avance.

## 1. Contexto

Una herramienta web al estilo de Python Tutor para Lua, pensada como apoyo
pedagógico en cursos de programación y algoritmos. El usuario escribe un
programa en un subconjunto de Lua 5.4 y lo ejecuta. Después puede recorrer la
ejecución paso a paso y ver en cada paso:

- el código con la línea actual resaltada,
- la pila de llamadas, con las variables locales de cada frame,
- las variables globales definidas por el programa,
- las tablas como objetos del heap, con las referencias que apuntan a ellas,
- la salida de consola acumulada hasta ese paso.

Hay controles para avanzar, retroceder y reproducir. Los errores de ejecución y
las construcciones fuera del subconjunto se reportan de forma explícita.

**Base:** el intérprete de `backend/`, escrito en Java con ANTLR 4.13.2 y un
Visitor (`Evaluator`). Ya ejecuta mucho más que el subconjunto (metatablas,
corrutinas, goto) y tiene 45 pruebas JUnit que lo comparan con `lua5.4`.

**Entrega:** domingo 13 de diciembre en la noche, con sustentación el lunes 14
(5 minutos de explicación y demo en vivo). Somos 3 personas.

### Subconjunto soportado

- **Tipos:** nil, boolean, número (entero y flotante), string, tabla y función
  (esta última solo como valor de las funciones del usuario).
- **Control:** `if`/`elseif`/`else`, `while`, `repeat … until`, `for` numérico,
  `for … in ipairs/pairs` y `break`.
- **Funciones:** funciones del usuario (`function f`, `local function`) con
  recursión y múltiples valores de retorno.
- **Librería:** `print`, `type`, `tostring`, `tonumber`, `ipairs`, `pairs`,
  `table.insert`, `table.remove`, las operaciones comunes de `string` (`len`,
  `sub`, `upper`, `lower`, `rep`, `format` básico) y de `math` (`floor`, `ceil`,
  `abs`, `max`, `min`, `sqrt`, `pi`, `huge`, `random`).
- **Fuera:** metatablas, corrutinas, `goto` y etiquetas, `<const>`/`<close>`,
  módulos (`require`), E/S de archivos, `load`, `pcall`/`error` y varargs `...`.

## 2. Decisiones tomadas

Son decisiones de quien escribió este plan y se pueden discutir en el primer
PR. Una vez fijadas, todas las tareas las asumen.

1. **La traza completa se calcula en el backend** y se envía de una vez. El
   frontend solo navega un arreglo de pasos por índice, así que retroceder es
   ir al índice anterior y no hay que deshacer nada. Como cada paso es un
   snapshot completo, la traza puede ser grande, así que se pone un **límite de
   1000 pasos** y se reporta como error si se supera. Ese límite también ataja
   los bucles infinitos.
2. **Se usa Spring Boot 3 sobre Java 17 en `backend/`**, con Maven y el plugin
   de ANTLR para generar el parser. Esto quiere decir:
   - La restricción de Java 8 y de no tener dependencias desaparece en esta
     rama. Esa entrega queda congelada en la rama `submission`.
   - **El intérprete pasa a un paquete** (`lua.interp`), porque desde un paquete
     con nombre no se pueden importar clases del paquete por defecto.
   - `Main` sigue funcionando como CLI, para no perder las pruebas actuales.
3. **El frontend usa React con Vite** en `frontend/`, Vitest para la lógica y
   Testing Library para los componentes. En desarrollo, Vite reenvía `/api` al
   backend.
4. **La granularidad del paso es como en Python Tutor.** Hay un paso antes de
   ejecutar cada sentencia (incluidas la condición de un `while`/`repeat` y la
   cabecera de cada iteración de un `for`), uno al entrar a una función y otro
   al retornar de ella, con los valores de retorno. Un paso final `end`
   muestra el estado final. Las funciones nativas (`print`, `table.insert`…)
   no abren frame.
5. **Las tablas tienen un id estable y secuencial** (1, 2, 3…), asignado la
   primera vez que la traza las ve. Las variables que contienen una tabla
   muestran una referencia a ese id.
6. **Los globales que se muestran son solo los del usuario.** Se oculta todo lo
   que ya venía en la tabla de globales al empezar (`print`, `math`…).
7. **El subconjunto se hace cumplir de dos formas.** Un validador estático
   recorre el árbol antes de ejecutar y rechaza la sintaxis prohibida, como
   `goto`, `<close>` o `...`. Además se usa una tabla de globales reducida que
   solo contiene la librería permitida, así que llamar `setmetatable` da
   *"función no soportada en el visualizador"* en vez de ejecutarse.

## 3. Contrato de la traza

Lo fija la tarea 0.1. Esta es su forma para que todos puedan arrancar.

```jsonc
// POST /api/trace   body: { "code": "..." }
{
  "status": "ok" | "runtime_error" | "syntax_error" | "unsupported" | "step_limit",
  "error": null | { "line": 5, "message": "intento de sumar un nil (variable 'x')" },
  "steps": [
    {
      "line": 3,                                   // null solo en "end"
      "event": "line" | "call" | "return" | "error" | "end",
      "stack": [                                   // de abajo (main) hacia arriba
        { "name": "main", "line": 7, "locals": [ { "name": "t", "value": V } ] },
        { "name": "fact", "line": 3, "locals": [ { "name": "n", "value": V } ],
          "returnValues": [V] }                    // solo en event = "return"
      ],
      "globals": [ { "name": "fact", "value": V } ],
      "heap": { "1": { "type": "table", "entries": [ { "key": V, "value": V } ] } },
      "stdout": "hola\n"                           // acumulado hasta este paso
    }
  ]
}
// V (valor):
//   { "type": "nil" } | { "type": "boolean", "value": true }
//   { "type": "integer", "value": 3 } | { "type": "float", "repr": "3.0" }
//   { "type": "string", "value": "hola" } | { "type": "table", "ref": 1 }
//   { "type": "function", "name": "fact", "line": 1 }
```

## 4. Estrategia de pruebas

- **Backend, pruebas de traza.** En JUnit se ejecuta un programa Lua corto y se
  afirma sobre pasos concretos, por ejemplo: *"en el paso donde `line == 3` por
  segunda vez, la pila tiene 3 frames y el de arriba es `fact` con `n = 1`"*.
  Para eso se escribe un pequeño DSL de aserciones en la tarea 1.1, que todas
  las tareas reutilizan.
- **Backend, regresión.** Las 45 pruebas actuales contra `lua5.4` deben seguir
  pasando después de mover el intérprete a Maven. Así se garantiza que el
  tracer no cambia la semántica.
- **Backend, API.** Pruebas con `MockMvc` del endpoint: status, forma del JSON
  y códigos de error.
- **Frontend, lógica.** Vitest para la navegación (siguiente, anterior, límites,
  reproducción) y para el formateo de valores.
- **Frontend, componentes.** Testing Library: dado un paso fijo (una fixture),
  se renderiza la pila, el heap o la consola esperados.
- **Fixtures compartidas.** En `shared/fixtures/*.json` van trazas de ejemplo
  que cumplen el contrato. El frontend las usa como datos de prueba y el backend
  comprueba que produce exactamente esas mismas trazas para sus programas
  (`*.lua` al lado). Ese es el pegamento entre los dos lados.
- **CI.** El workflow corre `mvn test` y `npm test`.

## 5. Reparto y calendario

Hay tres roles, que se pueden rotar:

- **Tracer:** backend y núcleo de la traza.
- **UI:** frontend.
- **Lenguaje:** validador, librería estándar, errores y fixtures.

| Cuándo | Tracer | UI | Lenguaje |
|---|---|---|---|
| Vie noche | 0.1 (los tres juntos), 0.2 | 0.3 | 0.1 (fixtures) |
| Sáb mañana | 1.1 | 1.2, 1.3 | 6.2 (no depende del tracer) |
| Sáb tarde | 3.1 | 2.2, 3.2 | 2.1 |
| Dom mañana | 5.1 | 4.2, 5.2 | 4.1, 6.1 |
| Dom tarde | 7.1 | 7.2 | 7.3 |
| Dom noche | congelar `main`, ensayo de la demo | | |

**Ruta mínima para la demo:** 0 → 1 → 2 → 3 → 5 → 7.3. Lo marcado como
*opcional* se hace solo si sobra tiempo.

---

## Slice 0: Fundaciones (vie noche)

Objetivo: los tres pueden trabajar en paralelo a partir de mañana sin
bloquearse entre sí.

### Tarea 0.1 ✅: Contrato de la traza y fixtures

- [x] Escribir `docs/trace-format.md` con el formato de la sección 3: cada
  campo, cuándo aparece y un ejemplo por cada tipo de valor.
- [x] Escribir a mano tres fixtures en `shared/fixtures/`, cada una con su
  programa `.lua` al lado:
  - `hello`: dos `print` y una global.
  - `fact`: factorial recursivo de 3.
  - `table`: crear una tabla y hacer `table.insert`.
- **Hecho cuando:** los tres revisan y aprueban el PR. Desde aquí, cambiar el
  contrato requiere un PR que actualice el documento y las fixtures.

### Tarea 0.2 ✅: Backend en Spring Boot con el intérprete intacto

- [x] Convertir `backend/` en un proyecto Maven con Spring Boot 3 y Java 17.
  ANTLR se genera desde `grammar/` con el plugin de Maven.
- [x] Mover las clases del intérprete al paquete `lua.interp` sin cambiar su
  comportamiento.
- [x] Hacer que `LuaTestCasesTest` y las pruebas unitarias corran con
  `mvn test`. `run_unit_tests.sh` y `build.sh` pueden quedar como envoltorios
  de Maven o eliminarse.
- [x] Añadir un endpoint `GET /api/health` que responda `ok`.
- [x] Actualizar el CI.
- **Cambia en el comportamiento:** nada para el intérprete. Aparece un servidor
  HTTP.
- **Pruebas:** las 45 actuales en verde con `mvn test`, más una prueba con
  `MockMvc` de `/api/health`.

### Tarea 0.3 ✅: Esqueleto del frontend

- [x] Crear `frontend/` con React, Vite y Vitest. Configurar el proxy de `/api`
  hacia `localhost:8080`.
- [x] Hacer una página con tres zonas vacías (código, estado y consola) y un
  componente que carga una fixture y muestra cuántos pasos tiene.
- **Pruebas:** una prueba de humo con Testing Library que renderiza la app con
  la fixture `hello` y encuentra el texto "N pasos".

---

## Slice 1: Esqueleto caminante (sáb mañana)

Objetivo: escribir código, darle a Ejecutar y recorrer los pasos viendo la
línea resaltada y la consola, de punta a punta, aunque todavía sin variables.

### Tarea 1.1 ✅: Tracer mínimo y endpoint `/api/trace`

- [x] Definir una interfaz de observador que el `Evaluator` notifica antes de
  cada sentencia (el punto natural es `Evaluator.exec`, que ya fija la línea).
  Sin observador, el intérprete se comporta igual que antes.
- [x] Crear un `TraceRecorder` que, por cada notificación, guarda un paso con
  `line`, `event: "line"` y `stdout` acumulado. Para eso hay que capturar la
  salida de `print` en un buffer por ejecución, no en `System.out`.
- [x] Crear `POST /api/trace`, que recibe `{code}`, ejecuta con un recorder
  nuevo (cada petición está aislada) y devuelve `{status: "ok", steps}`.
- [x] Escribir el **DSL de aserciones de traza** para las pruebas, por ejemplo
  `trace("…").step(2).hasLine(2).stdoutIs("a\n")`.
- **Pruebas:**
  - `print("a")` seguido de `print("b")` da 3 pasos: líneas 1 y 2, y un paso
    `end`. El stdout del paso 2 es `"a\n"` y el del `end` es `"a\nb\n"`.
  - Un `while` que itera 3 veces genera un paso para la condición en cada
    iteración.
  - Dos peticiones seguidas no mezclan su salida.
  - Las 45 pruebas de regresión siguen pasando.

### Tarea 1.2 ✅: Vista de código y navegación

- [x] Mostrar el código con números de línea, resaltando la línea del paso
  actual.
- [x] Añadir los botones Primero, Anterior, Siguiente y Último, y el indicador
  "Paso k de N". Los botones se deshabilitan en los extremos.
- [x] Añadir un panel de consola que muestra `stdout` del paso actual.
- [x] Separar la navegación como lógica pura, en un hook o reducer sin UI.
- **Pruebas:**
  - En Vitest, el reducer no pasa de 0 ni de N-1, y Último lleva a N-1.
  - En Testing Library, con la fixture `hello`, al dar Siguiente cambia la línea
    resaltada y la consola.

### Tarea 1.3 ✅: Editor y conexión con el backend

- [x] Añadir un área de texto para escribir el código y los botones Ejecutar y
  Editar. Ejecutar llama a `/api/trace` y pasa a modo visualización; Editar
  vuelve al editor sin perder el código.
- [x] Mostrar un estado de carga y un mensaje si el backend no responde.
- **Pruebas:** con `fetch` simulado, Ejecutar envía el código y pasa a modo
  visualización con los pasos recibidos.
- **Hecho cuando:** en local, escribir dos `print`, ejecutar y recorrer los
  pasos funciona de punta a punta.

---

## Slice 2: Variables y valores (sáb)

Objetivo: en cada paso se ven las globales y los locales con sus valores, y se
distingue cada tipo.

### Tarea 2.1 ✅: Snapshot de variables en el backend

- [x] El paso incluye `globals`, que son las claves de la tabla de globales que
  no existían al empezar, en orden de creación.
- [x] El paso incluye un único frame `main` con sus locales visibles, en orden
  de declaración. Si hay *shadowing*, se muestra la variable más interna. Para
  respetar el orden, `Scope` debe usar `LinkedHashMap`.
- [x] Serializar los valores según el contrato. Un `10` y un `10.0` se
  distinguen (`integer` frente a `float` con `repr: "10.0"`). Los strings van
  sin comillas en el JSON.
- [x] Las variables locales de un `for` (el índice, `k` y `v`) aparecen mientras
  dura el bucle y desaparecen al salir.
- **Pruebas:**
  - `local x = 1; x = x + 0.5` da `x: integer 1` y luego `x: float "1.5"`.
  - `local x = 1; do local x = 2 end` muestra `x = 2` dentro del `do` y `x = 1`
    fuera.
  - Las globales no incluyen `print` ni `math`.
  - El índice de `for i = 1, 3` toma los valores 1, 2 y 3 en los pasos de la
    cabecera.
  - En `repeat local y = … until y > 3`, la condición ve el `y` del cuerpo.
  - Un `break` dentro de un `while` salta a la sentencia siguiente al bucle, y
    las locales del bucle desaparecen.
  - `for i, v in ipairs({10, 20})` muestra `i, v` igual a `1, 10` y `2, 20`.
    `pairs` sobre `{a = 1}` muestra `k = "a"`.

### Tarea 2.2 ✅: Panel de variables en el frontend

- [x] Mostrar un panel "Globales" y un frame "main" con una tabla de nombre y
  valor.
- [x] Añadir un formateador de valores:
  - `nil` en gris,
  - booleanos,
  - enteros tal cual, flotantes con su `repr`,
  - strings entre comillas,
  - funciones como `función fact`,
  - tablas como una referencia (por ahora el texto `tabla #1`).
- [x] Resaltar las variables que cambiaron respecto al paso anterior.
- **Pruebas:**
  - En Vitest, el formateador cubre cada tipo de valor.
  - En Testing Library, una fixture con un cambio de valor marca esa variable
    como cambiada.

---

## Slice 3: Funciones y pila de llamadas (sáb tarde)

Objetivo: ver cómo se apilan y desapilan los frames en una recursión, con los
valores que retorna cada llamada.

### Tarea 3.1 ✅: Frames en el backend

- [x] Mantener una pila explícita de frames en el recorder. Se apila al entrar
  a una `LuaClosure` (evento `call`, en la línea de la definición) y se
  desapila al salir (evento `return`, con `returnValues`).
- [x] El frame toma su nombre de la expresión llamada: `fact`, `t.f` o
  `función anónima` cuando no tiene nombre.
- [x] Cada frame muestra sus propios locales: los parámetros y los declarados
  dentro.
- [x] Cubrir los retornos múltiples. `return a, b` muestra los dos valores, y
  `local x, y = f()` los recibe.
- **Pruebas:**
  - En `fact(3)`, el máximo de frames es 4 (main y tres de `fact`), con `n`
    igual a 3, 2 y 1 de abajo arriba.
  - Los `return` aparecen en orden inverso y retornan 1, 2 y 6.
  - Una función que retorna `a, b` produce un paso `return` con 2 valores.
  - Llamar a `print` no abre frame.

### Tarea 3.2 ✅: Pila de llamadas en el frontend

- [x] Mostrar los frames apilados, con el actual arriba y destacado. En un
  paso `return`, se muestra "retorna: …" en el frame que sale.
- [x] Usar la fixture `fact` para el caso visual de la recursión.
- **Pruebas:** en Testing Library, con la fixture `fact` en el paso de máxima
  profundidad, se ven 4 frames y el de arriba tiene `n = 1`.

---

## Slice 4: Tablas en el heap (sáb tarde → dom mañana)

Objetivo: las tablas se ven como objetos separados, y dos variables que apuntan
a la misma tabla muestran la misma referencia.

### Tarea 4.1 ✅: Heap en el backend

- [x] Asignar a cada tabla alcanzable desde una variable visible un id estable
  la primera vez que se ve, en un mapa por identidad.
- [x] El paso incluye `heap`, con las tablas alcanzables (también las anidadas)
  y sus entradas. La parte array va primero y en orden, y el resto después en
  orden de inserción. Las tablas que ya no son alcanzables no aparecen.
- [x] Las referencias circulares no rompen la serialización.
- **Pruebas:**
  - `local a = {}; local b = a` hace que ambas variables tengan el mismo `ref`.
  - Después de `table.insert(a, 5)`, el heap muestra `[1] = 5`.
  - `t.self = t` serializa sin bucle infinito.
  - Una tabla anidada `{ {1}, {2} }` produce 3 objetos en el heap.

### Tarea 4.2 ✅: Panel del heap en el frontend

- [x] Añadir una columna "Heap" con una tarjeta por tabla (`tabla #id`) con sus
  pares clave → valor.
- [x] Al pasar el mouse sobre una referencia en una variable, se resalta la
  tarjeta correspondiente.
- *(Las flechas SVG de la variable a la tarjeta pasaron a "Tareas opcionales".)*
- **Pruebas:** en Testing Library, con la fixture `table`, se renderiza la
  tarjeta `#1` con sus entradas, y la variable que la referencia muestra
  `#1`.

---

## Slice 5: Errores explícitos (dom mañana)

Objetivo: cuando algo falla, el usuario ve qué pasó, en qué línea y en qué
estado quedó el programa.

### Tarea 5.1 ✅: Errores en el backend

- [x] **Errores de sintaxis:** registrar un listener de errores en ANTLR y
  devolver `status: "syntax_error"` con la línea y el mensaje, sin pasos.
- [x] **Errores de runtime:** devolver `status: "runtime_error"`. Los pasos
  hasta el error se conservan y se añade un último paso con
  `event: "error"`, la línea y el mensaje.
- [x] **Límite de pasos:** al llegar a 1000 pasos, la ejecución se detiene con
  `status: "step_limit"` y el mensaje "El programa superó 1000 pasos (¿bucle
  infinito?)".
- [x] **Recursión infinita:** se reporta como error de runtime (desbordamiento
  de pila), no como un 500.
- **Pruebas:**
  - `x = 1 +` da un error de sintaxis en la línea 1.
  - `local t = nil; print(t.x)` da un error de runtime en la línea correcta,
    con los pasos previos conservados.
  - `while true do end` da `step_limit`.
  - `function f() return f() end f()` da un error de runtime y el servidor no
    se cae.

### Tarea 5.2 ✅: Errores en el frontend

- [x] Para un error de sintaxis o una construcción no soportada, se muestra un
  banner con la línea, y esa línea se marca en el editor.
- [x] Para un error de runtime o el límite de pasos, se permite navegar
  normalmente. El último paso resalta la línea en rojo y muestra el mensaje en
  la consola.
- **Pruebas:** en Testing Library, una fixture con error de runtime muestra el
  mensaje en el último paso y no en los anteriores.

---

## Slice 6: El subconjunto, exacto (dom)

Objetivo: lo que está fuera del subconjunto se rechaza con un mensaje claro, y
lo que está dentro funciona, incluida la librería prometida.

### Tarea 6.1 ✅: Validador del subconjunto

- [x] Recorrer el árbol antes de ejecutar y rechazar con
  `status: "unsupported"`, la línea y el nombre de la construcción:
  - `goto` y `::etiqueta::`,
  - `<const>` y `<close>`,
  - `...` (varargs),
  - definición de métodos con `:` (*decisión: fuera, por simplicidad*).
- [x] Reportar todas las construcciones encontradas, no solo la primera.
- **Pruebas:** un caso por cada construcción prohibida, con su línea, y un
  programa válido largo que pasa sin quejas.

### Tarea 6.2 ✅: Librería estándar del visualizador

- [x] Crear una tabla de globales propia del visualizador que **solo** contiene
  la librería del subconjunto (sección 1). El CLI conserva la completa.
- [x] Implementar lo que falta hoy:
  - `tonumber`,
  - `table.insert` (con y sin posición),
  - `table.remove`,
  - `string.len`, `sub`, `upper`, `lower`, `rep` y `format` con `%d`, `%s`,
    `%f` y `%.Nf`,
  - `math.floor`, `ceil`, `abs`, `max`, `min`, `sqrt`, `huge` y `random`
    (este último con semilla fija para que la traza sea reproducible).
- [x] Llamar a algo fuera de la librería, como `setmetatable(...)` o
  `coroutine.create(...)`, da el error "'setmetatable' no está soportado en el
  visualizador" en la línea de la llamada.
- **Pruebas:**
  - Una prueba por función nueva. Donde aplique, el resultado se compara con
    `lua5.4`, reutilizando el mecanismo de secciones existente.
  - `setmetatable` produce el error de no soportado.

---

## Slice 7: Reproducción y demo (dom tarde)

### Tarea 7.1 ✅: Docker y arranque en un comando

- [x] Crear Dockerfiles de backend y frontend y un `docker-compose.yaml` que
  levante todo con `docker compose up`.
- [x] Documentar en el `README.md` raíz cómo correrlo en local, con Docker o
  sin él.
- **Pruebas:** en una máquina limpia, `docker compose up` deja la app
  funcionando en `localhost`, verificado a mano por otra persona del equipo.

### Tarea 7.2 ✅: Reproducir

- [x] Añadir un botón Reproducir/Pausa que avanza un paso cada cierto
  intervalo, con un selector de velocidad, y se detiene al llegar al final.
- [x] Añadir un slider para saltar a cualquier paso.
- *(Los atajos de teclado pasaron a "Tareas opcionales".)*
- **Pruebas:** en Vitest, con timers falsos, la reproducción avanza un paso por
  tick, se detiene en el último y la pausa congela el índice.

### Tarea 7.3: Ejemplos y guion de la demo

- [x] Añadir un selector de ejemplos precargados:
  1. factorial recursivo,
  2. bubble sort sobre una tabla,
  3. retorno múltiple (mínimo y máximo),
  4. `for … in pairs` sobre un diccionario,
  5. error de runtime,
  6. construcción no soportada.
- [x] Escribir `docs/demo.md` con el guion de 5 minutos: qué es (1 min),
  arquitectura ANTLR → Visitor → traza → React (1 min) y demo con los ejemplos
  1, 2 y 5 (3 min).
- [ ] Hacer un ensayo con cronómetro. *(Pendiente del equipo: el guion trae casillas para anotar los tiempos.)*
- **Pruebas:** cada ejemplo precargado tiene una prueba en el backend que
  verifica que se ejecuta con el `status` esperado, para que la demo no se
  rompa por un cambio de último minuto.

---

## Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| La migración a Maven o a un paquete rompe el intérprete y bloquea a todos | La tarea 0.2 va primero y sin cambios de lógica. Las 45 pruebas son la red de seguridad. |
| Frontend y backend discrepan en el JSON | Contrato en 0.1, fixtures compartidas y pruebas en ambos lados contra ellas. |
| Trazas enormes (bucles, tablas grandes) | Límite de 1000 pasos. Solo van al heap las tablas alcanzables. |
| Nombre de la función en el frame | Se toma del texto de la expresión llamada y, si no hay, se usa `función anónima`. Nadie se bloquea por esto. |
| No llegar a tiempo | Ruta mínima 0 → 1 → 2 → 3 → 5 → 7.3. `main` siempre demostrable. Congelar el domingo a las 21:00. |

---

## Tareas opcionales

Se hacen solo si sobra tiempo; no están en la ruta mínima de la demo.

### Opcional A: Flechas del heap (de la tarea 4.2)

- [ ] Dibujar flechas SVG desde cada variable que referencia una tabla hasta su
  tarjeta en el heap, como en Python Tutor. Hoy la relación se ve con el texto
  `tabla #id` y con el resaltado al pasar el mouse.

### Opcional B: Atajos de teclado (de la tarea 7.2)

- [ ] ← y → para moverse entre pasos y la barra espaciadora para reproducir o
  pausar.
