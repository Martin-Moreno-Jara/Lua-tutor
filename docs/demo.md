# Guion de la demo (5 minutos)

Sustentación del lunes 14: 5 minutos de explicación y demo en vivo. El tiempo está repartido así:

| Minutos | Parte |
|---|---|
| 0:00 – 1:00 | Qué es |
| 1:00 – 2:00 | Arquitectura |
| 2:00 – 5:00 | Demo en vivo (ejemplos 1, 2 y 5) |

## Antes de empezar (checklist)

- [ ] `docker compose up --build` corriendo y la app abierta en <http://localhost:3000>
      (sin Docker: backend con `mvn spring-boot:run` y frontend con `npm run dev`, en <http://localhost:5173>).
- [ ] Una prueba rápida: cargar el ejemplo "Factorial recursivo", Ejecutar y Reproducir.
- [ ] Ventana del navegador a pantalla completa y zoom que se lea desde atrás.
- [ ] Este guion y `docs/trace-format.md` a mano por si preguntan por el formato.

## 0:00 – 1:00 · Qué es

- Una herramienta web al estilo de **Python Tutor, pero para Lua**: escribes un programa, lo ejecutas
  y lo recorres paso a paso.
- Sirve de apoyo pedagógico en cursos de programación y algoritmos: ver **qué hace el computador**
  en cada línea en vez de imaginarlo.
- En cada paso se ve: el código con la línea actual, la **pila de llamadas** con las variables de cada
  frame, las **globales**, las **tablas como objetos del heap** (dos variables que apuntan a la misma
  tabla comparten tarjeta) y la **salida de consola**.
- Se puede avanzar, retroceder, saltar con el slider y reproducir a distintas velocidades.
- Soporta un subconjunto de Lua 5.4: tipos básicos, `if`/`while`/`repeat`/`for`, funciones con recursión
  y retorno múltiple, tablas y una librería pequeña (`print`, `table.insert`, `string.*`, `math.*`…).
  Lo que queda fuera (metatablas, corrutinas, `goto`, `pcall`…) se rechaza con un mensaje claro.

## 1:00 – 2:00 · Arquitectura

```
código Lua ──► ANTLR (parser) ──► Visitor (Evaluator) ──► traza JSON ──► React
              gramática Lua 5.4    intérprete en Java     lista de pasos   solo la navega
```

1. **ANTLR 4** genera el parser a partir de la gramática de Lua 5.4.
2. Un **Visitor** (`Evaluator`) recorre el árbol y ejecuta el programa. Es el intérprete del curso, que
   ya se comparaba contra `lua5.4` real.
3. El intérprete avisa a un **observador** antes de cada sentencia y al entrar y salir de una función. El
   `TraceRecorder` guarda en cada aviso una **foto completa** del estado (pila, globales, heap, salida).
4. El backend (Spring Boot) devuelve **toda la traza de una vez** por `POST /api/trace`. El formato es un
   contrato (`docs/trace-format.md`) con fixtures compartidas por los dos lados.
5. El frontend (React) **solo navega un arreglo de pasos**: retroceder es ir al índice anterior, no hay
   nada que deshacer.

Si sobra un segundo: un validador estático rechaza la sintaxis fuera del subconjunto antes de ejecutar;
hay un tope de 1000 pasos (ataja los bucles infinitos) y 200 llamadas apiladas; y las pruebas comparan
el intérprete con `lua5.4` real.

## 2:00 – 5:00 · Demo en vivo

Usa el selector **"Cargar un ejemplo…"** de la pantalla del editor, luego **Ejecutar**.

### Ejemplo 1 · Factorial recursivo (≈ 1 min)

1. Cargar "Factorial recursivo" y Ejecutar (19 pasos).
2. Avanzar con **Siguiente** hasta que la pila tenga 5 frames (`main` y cuatro `fact`) y señalar que `n`
   vale 4, 3, 2, 1 de abajo hacia arriba.
3. Seguir avanzando: en los pasos `return` el frame que sale muestra **"retorna: …"** (1, 2, 6, 24).
4. Cerrar con la consola: `24`.

> Frase: *"cada llamada tiene su propio frame y sus propias variables; así se ve por qué la recursión funciona"*.

### Ejemplo 2 · Bubble sort (≈ 1 min)

1. Cargar "Bubble sort sobre una tabla" y Ejecutar (53 pasos).
2. **Reproducir** a velocidad Rápida: la tarjeta `tabla #1` del heap cambia y las variables que cambiaron
   respecto al paso anterior salen **resaltadas**.
3. Pausa, usar el **slider** para saltar a la mitad y **Anterior** para mostrar que se puede retroceder.
4. Pasar el mouse sobre `tabla #1` en la variable `t`: se resalta su tarjeta en el heap.
5. Al final la consola imprime `1 2 3 5 8 9`.

### Ejemplo 5 · Error de runtime (≈ 1 min)

1. Volver a **Editar**, cargar "Error de runtime" y Ejecutar (4 pasos).
2. Recorrer hasta el último paso: la **línea queda en rojo** y la consola muestra
   `Error en la línea 4: attempt to index a nil value`, justo debajo de lo que se alcanzó a imprimir.
3. Resaltar que **la ejecución se puede navegar hasta el error** y ver en qué estado quedó el programa
   (`persona = nil`).

> Si sobra tiempo: cargar "Construcción no soportada (goto)". El programa **no se ejecuta**: el banner
> dice la línea y la construcción, y la línea se marca en el editor.

## Plan B

| Si pasa… | Haz… |
|---|---|
| El backend no responde | `docker compose restart backend` o, sin Docker, volver a levantar `mvn spring-boot:run`. La app avisa "No se pudo conectar con el backend". |
| El puerto 3000 está ocupado | `WEB_PORT=4000 docker compose up`. |
| Un ejemplo se ve raro | Volver a **Editar** y recargarlo desde el selector. |
| Se acaba el tiempo | Saltar el ejemplo 5 y cerrar con la conclusión. |

## Preguntas que pueden hacer

- **¿Por qué se calcula toda la traza en el backend?** Para que el frontend solo navegue un arreglo:
  retroceder es gratis y no hay que deshacer estado. El costo es el tamaño, por eso el tope de 1000 pasos.
- **¿Por qué no soporta `pcall`, metatablas o corrutinas?** El intérprete las ejecuta, pero se dejaron
  fuera del visualizador para que cada paso sea simple de explicar; un validador y una librería reducida
  lo hacen cumplir.
- **¿Cómo saben que el intérprete es correcto?** Las pruebas lo comparan byte a byte con la salida de
  `lua5.4` real, y las trazas se comprueban contra fixtures compartidas por backend y frontend.
- **¿Qué pasa con un bucle infinito?** Se detiene a los 1000 pasos con un `step_limit`, y se puede
  navegar lo que alcanzó a ejecutar.

## Ensayo con cronómetro

- [ ] Primer ensayo: ___ min ___ s
- [ ] Segundo ensayo (con los ajustes): ___ min ___ s

Meta: cerrar entre 4:30 y 5:00. Si la demo va larga, recortar el ejemplo 5 antes que la arquitectura.
