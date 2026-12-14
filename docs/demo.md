# Guion de la sustentación (menos de 5 minutos)

Sustentación del lunes 14. El texto en cursiva es lo que se dice; lo demás son indicaciones.
Las partes siguen el orden que pide la asignación. La demo va en el medio para que lo que se
cuenta de la implementación se vea funcionando, y las pruebas y conclusiones cierran.

| Tiempo | Parte | Qué se hace |
|---|---|---|
| 0:00 – 0:10 | Título y autores | Diapositiva |
| 0:10 – 0:40 | Introducción | Motivación, antecedentes y objetivo |
| 0:40 – 1:00 | Propuesta | Qué es y qué muestra |
| 1:00 – 1:30 | Implementación | Diagrama de flujo |
| 1:30 – 4:00 | Demo en vivo | Ejemplos 1, 2 y 5 |
| 4:00 – 4:40 | Pruebas y conclusiones | Cierre |
| 4:40 – 4:50 | Referencias | Diapositiva, sin leer |

Total esperado: unos 4:45. Hay ~10 s de holgura para cambios de pantalla.


## 1. Título y autores (0:00 – 0:10)

**Lua Tutor: visualizador paso a paso de programas en Lua**

- Martin Moreno Jara
- Camilo Londoño Moreno
- Juan David Ardila Diaz

> *Buenos días, somos el grupo de Lua Tutor, el proyecto final de la asignatura.*


## 2. Introducción (0:10 – 0:40)

**Motivación**

> *Todos conocemos Lua porque fue el lenguaje de los entregables. Y seguro más de una vez nos habría
> servido ver qué pasaba por dentro: qué valía una variable en cada línea, cuántas veces se llamaba
> una función, qué tabla compartían dos variables. La ejecución de un programa no se ve, y por eso
> cuesta entender la sintaxis y la semántica.*

**Antecedentes**

> *Esto ya existe para otros lenguajes: Python Tutor es el referente, y hay equivalentes para Java o
> C++. Para Lua no conocemos una herramienta parecida.*

**Objetivo**

> *Nuestro objetivo es una herramienta didáctica para visualizar programas básicos en Lua: variables,
> funciones, recursión y tablas.*


## 3. Propuesta (0:40 – 1:00)

> *Lua Tutor es una aplicación web: se escribe el código, se ejecuta y se recorre paso a paso, hacia
> adelante, hacia atrás o con reproducción automática. En cada paso se ve la línea actual, la pila de
> llamadas con sus variables y valores de retorno, las globales, las tablas como objetos aparte, y la
> consola.*
>
> *Los errores de sintaxis, o el uso de algo fuera del subconjunto que soportamos, se rechazan antes de
> ejecutar, indicando la línea. Los errores en ejecución sí se pueden recorrer, hasta el punto exacto
> donde ocurrieron.*


## 4. Implementación (1:00 – 1:30)

Mostrar el diagrama:

```
código Lua ──► ANTLR (parser) ──► Visitor (Evaluator) ──► traza JSON ──► React
              gramática Lua 5.4    intérprete en Java     lista de pasos   solo la navega
```

> *Partimos del intérprete que hicimos en el tercer entregable: la gramática en ANTLR y un Visitor que
> ejecuta el árbol. Le añadimos un observador que, antes de cada sentencia y al entrar o salir de una
> función, guarda una foto completa del estado.*
>
> *El backend, en Spring Boot, ejecuta el programa y devuelve todas esas fotos de una vez, como un JSON.
> El frontend, en React, solo recorre esa lista: retroceder es simplemente ir al paso anterior. El
> formato es un contrato compartido por los dos lados, y todo se levanta con un solo comando de Docker.*


## 5. Demo en vivo (1:30 – 4:00)

Antes de empezar: la app ya abierta en <http://localhost:3000>, en la pantalla del editor.
Usar el selector **"Cargar un ejemplo…"** y luego **Ejecutar**.

### Ejemplo 1 · Factorial recursivo (≈ 50 s)

1. Cargar "Factorial recursivo" y Ejecutar (19 pasos).
2. Avanzar con **Siguiente** hasta tener 5 frames (`main` y cuatro `fact`): `n` vale 4, 3, 2, 1.
3. Seguir: en los pasos `return` el frame muestra **"retorna: …"** (1, 2, 6, 24). Consola: `24`.

> *Cada llamada tiene su propio frame y sus propias variables; así se ve por qué funciona la recursión.*

### Ejemplo 2 · Bubble sort (≈ 55 s)

1. Cargar "Bubble sort sobre una tabla" y Ejecutar (53 pasos).
2. **Reproducir** a velocidad Rápida: la tarjeta `tabla #1` cambia y lo que cambió respecto al paso
   anterior sale resaltado.
3. Pausar, saltar con el **slider** a la mitad y usar **Anterior** para mostrar que se puede retroceder.
4. Pasar el mouse sobre `tabla #1` en la variable `t`: se resalta su tarjeta en el heap.

> *Las tablas viven en el heap, y las variables solo apuntan a ellas. Final: `1 2 3 5 8 9`.*

### Ejemplo 5 · Error de ejecución (≈ 40 s)

1. Volver a **Editar**, cargar "Error de runtime" y Ejecutar (4 pasos).
2. Recorrer hasta el último paso: la línea queda en rojo y la consola muestra
   `Error en la línea 4: attempt to index a nil value`.

> *Aquí el programa falla, pero igual podemos navegar hasta el error y ver en qué estado quedó
> (`persona = nil`).*

Si sobra tiempo, solo si sobra: "Construcción no soportada (goto)". No se ejecuta; el banner indica
la línea y la construcción.


## 6. Pruebas y validación (4:00 – 4:25)

> *Para validar usamos más de 450 pruebas automáticas entre backend y frontend. Lo más importante: el
> intérprete se compara con la salida del Lua 5.4 real, y las trazas se comprueban contra ejemplos
> compartidos por el backend y el frontend. Cubrimos programas correctos, errores de sintaxis y de
> ejecución, construcciones no soportadas y bucles infinitos, que se detienen a los 1000 pasos. Además
> probamos de punta a punta en el navegador con los ejemplos que acaban de ver.*


## 7. Conclusiones (4:25 – 4:40)

> *Lua Tutor cumple su objetivo: permite ver cómo se ejecuta un programa básico en Lua. Su límite es
> el subconjunto soportado: no hay metatablas, corrutinas ni `pcall`. Como trabajo futuro: ampliar ese
> subconjunto, dibujar flechas entre variables y tablas, colorear el código en el editor y traducir los
> mensajes de error.*


## 8. Referencias (4:40 – 4:50)

Solo en la diapositiva:

- Guo, P. J. (2013). *Online Python Tutor: Embeddable Web-Based Program Visualization for CS Education*. SIGCSE '13.
- Ierusalimschy, R., de Figueiredo, L. H., Celes, W. *Lua 5.4 Reference Manual*. <https://www.lua.org/manual/5.4/>
- Parr, T. (2013). *The Definitive ANTLR 4 Reference*. Pragmatic Bookshelf.
- Documentación de Spring Boot y de React.


## Plan B

| Si pasa… | Haz… |
|---|---|
| El backend no responde | `docker compose restart backend` o, sin Docker, volver a levantar `mvn spring-boot:run`. La app avisa "No se pudo conectar con el backend". |
| El puerto 3000 está ocupado | `WEB_PORT=4000 docker compose up`. |
| Un ejemplo se ve raro | Volver a **Editar** y recargarlo desde el selector. |
| Se acaba el tiempo | Saltar el ejemplo 5 y pasar a pruebas y conclusiones. |


## Preguntas que pueden hacer

- **¿Por qué se calcula toda la traza en el backend?** Para que el frontend solo navegue un arreglo:
  retroceder es gratis y no hay que deshacer estado. El costo es el tamaño, por eso el tope de 1000 pasos
  (y 200 llamadas apiladas).
- **¿Por qué no soporta `pcall`, metatablas o corrutinas?** El intérprete del curso las ejecuta, pero se
  dejaron fuera del visualizador para que cada paso sea simple de explicar; un validador estático y una
  librería reducida lo hacen cumplir.
- **¿Cómo saben que el intérprete es correcto?** Las pruebas lo comparan con la salida de `lua5.4` real
  (guardada en el repo), y las trazas se comprueban contra fixtures compartidas.
- **¿Qué pasa con un bucle infinito?** Se detiene a los 1000 pasos con un `step_limit`, y se puede
  navegar lo que alcanzó a ejecutar.


## Ensayo con cronómetro

- [ ] Primer ensayo: ___ min ___ s
- [ ] Segundo ensayo (con los ajustes): ___ min ___ s

Meta: terminar en menos de 5:00. Si va largo, recortar primero el ejemplo 5 y luego la lectura de
la motivación.
