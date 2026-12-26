# Subagente: revisión final de la spec

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 09:46:41

> Eres revisor independiente. Revisa la especificación de una migración RPG a Spring Boot justo antes de que se genere el código. Quien la implemente seguirá la spec al pie de la letra, así que busca errores, vacíos y ambigüedades que producirían un servicio incorrecto o pruebas imposibles. Responde en español.
>
> Carpeta: `` (rama `candidato/jose-osorio`). Hay cambios sin commit: míralos con `git diff` y revisa la versión en disco.
>
> A revisar: `spec/spec.md`, `spec/diferencias-aceptadas.csv`, `docs/adr/0001-desviaciones-del-legado.md` y los cambios de `AI_LOG.md`.
> Fuentes: `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv`, `golden/casos.csv`, `README.md` (Retos 1 y 3), `CLAUDE.md`, `.claude/skills/paridad-rpg/`, `service/` (pom, configuración, migraciones, pruebas) y `.github/workflows/ci.yml`.
>
> Decisiones ya tomadas por el candidato; no las reabras, solo comprueba que estén bien descritas y sean coherentes: R03 si el embargo iguala o supera el saldo; calendario de festivos vigente; 90% truncado al peso; antigüedad en meses calendario; no se envían las preguntas al panel, pero la lista se conserva; rechazos de negocio con `201`; negativos en saldo, embargo o matrícula con `400`; año sin calendario con `422`; autenticación fuera del alcance.
>
> Límites:
> - Solo lectura en esa carpeta: no edites archivos, configuración de git ni hagas commit, push, fetch o pull. Otra sesión trabaja ahí.
> - No mires `main` remoto, ramas, PR ni comentarios de GitHub (contienen soluciones de otros candidatos), ni transcripciones, notas o scratchpads de otras sesiones.
> - Experimentos solo en `<ruta local>` (créala). Usa `python -I`. Cada script debe terminar en alrededor de un minuto; lanza en paralelo lo independiente. Un hook del proyecto bloquea algunos `git commit`: no los necesitas, no intentes evitarlo.
>
> Qué comprobar, con evidencia:
> 1. Deriva las reglas del RPG antes de leer la spec y compáralas: condiciones, orden, truncados, precisión, fechas y valores en rechazos.
> 2. Simulador propio del RPG literal y de la spec: paridad total, ids exactos de diferencias, valores de `diferencias-aceptadas.csv`, y todos los ejemplos Gherkin con datos, incluidos los nuevos. Compara RPG y spec con entradas aleatorias y con valores límite.
> 3. Coherencia tras los ajustes recientes: que no queden textos que den algo por pendiente o por confirmado por el negocio cuando no lo está, ni cifras o referencias contradictorias entre secciones, ADR, bitácora, `CLAUDE.md` y la skill.
> 4. Contrato REST, con ojos de quien lo implementa: cada entrada posible debe tener una única respuesta definida. Prueba mentalmente y, si es barato, con un experimento mínimo en Spring Boot 3.3.5 y Java 21 (copia `service/` a tu carpeta) lo que el framework hace por defecto y lo que la spec pide: números entre comillas, `100.0`, notación exponencial, valores fuera de precisión, fechas con hora o imposibles, propiedades desconocidas o duplicadas, cuerpo vacío, `null`, UUID mal formado, 404 de ruta, 405, 406, 415, 500, y el `Location`. Señala lo que la spec exige y el framework no da solo, porque hay que implementarlo.
> 5. Persistencia: tipos, nulos, normalización, compatibilidad entre H2 en modo PostgreSQL y PostgreSQL 16, caracteres que PostgreSQL no admite, y si `V2` en adelante encaja con el esqueleto.
> 6. Calendario: qué pasa en los límites de 2023 y 2027, y si la regla da un único resultado.
> 7. Que cada regla y cada caso borde marcado «No» tenga un ejemplo o un criterio con el que escribir su prueba.
> 8. Que `spec/spec.md` siga cumpliendo todo lo que el README pide en el Reto 1.
>
> Distingue error objetivo de preferencia. No reportes estilo ni fuerces hallazgos; tampoco propongas ampliar el alcance sin necesidad.
>
> Entrega:
> - Veredicto: LISTA, LISTA CON AJUSTES o NO LISTA.
> - Hallazgos por severidad (Bloqueante, Importante, Menor): archivo:línea, evidencia, consecuencia y texto exacto de reemplazo.
> - Cifras obtenidas.
> - Qué revisaste sin hallazgos y qué no pudiste verificar.
> - Rutas de tus scripts.

## Claude · 09:46:43

Empiezo por las fuentes, antes de leer la spec.

*Herramientas: Bash 19, Write 1.*

**Informe final:**

> # Revisión independiente de la spec de RETCES01
>
> ## Veredicto: LISTA CON AJUSTES
> Las reglas de negocio, las cifras y las 9 diferencias son correctas. No hay bloqueantes. Los ajustes son del contrato REST (3 importantes) y de ejemplos que faltan (menores). Ninguno cambia una regla ni la paridad.
>
> Nota: otra sesión editó `spec/spec.md` y `AI_LOG.md` a las 09:49:40, durante mi revisión. Releí las partes que cambiaron (sección 9 y fila R3 de `AI_LOG.md`) y repetí la simulación. Las líneas citadas son de esa versión.
>
> ## Bloqueante
> Ninguno.
>
> ## Importante
>
> **I1. Un `406` puede dejar la simulación guardada. `spec/spec.md:173`**
> - Evidencia: en Spring Boot 3.3.5, un `POST` con `Accept: application/xml` responde `406` **y deja 1 fila en la tabla**. El controlador se ejecuta antes de que falle la escritura de la respuesta. La spec solo dice «no se guarda nada» para el `422`, y en Gherkin para el `400`.
> - Consecuencia: el cliente ve un error, reintenta y deja simulaciones huérfanas.
> - Reemplazar la línea 173 por:
> ```
> | `404`, `405`, `406`, `415` | Ruta, método o tipo de contenido no admitidos. Sin `codigoResultado`. No se guarda nada: el `406` se decide antes de simular |
> ```
> - Implementación: `produces = application/json` en el `@PostMapping`. Es el mecanismo estándar; no ejecuté esa variante.
>
> **I2. Hay cuerpos de entrada sin respuesta definida. `spec/spec.md:169`, `:183` y `:186`**
>
> | Entrada | Qué hace el framework (DTO `record`) | Qué dice la spec |
> | --- | --- | --- |
> | Propiedad duplicada (`montoSolicitado` dos veces) | **`500`** | Nada |
> | Texto después del objeto (`{...} xyz`, `{...}{...}`) | `201`; ignora el resto | Ambiguo: ¿es «JSON mal formado»? |
> | Propiedad desconocida | `201`; la ignora | Nada |
> | `valorMatricula: null` con motivo distinto de `ED` | Lo decide el código | Ambiguo: «si falta» no aclara si incluye nulo |
>
> - Consecuencia: un error del cliente sale como `500`, y dos implementaciones fieles a la spec responderían distinto.
> - Reemplazar la línea 169 por:
> ```
> | `400` | JSON mal formado, con propiedades repetidas o con texto después del objeto; campo obligatorio ausente o nulo; o dato que no cabe en el tipo legado |
> ```
> - En la línea 183, cambiar «si falta en otro motivo, se toma 0» por «si falta o es nulo en otro motivo, se toma 0».
> - Añadir al final de la línea 186: «Las propiedades desconocidas se ignoran.» Es el comportamiento por defecto; si se prefiere rechazarlas, basta con decirlo.
>
> **I3. `500` y logs se contradicen. `spec/spec.md:174` y `:193`**
> - La línea 174 manda «la causa solo va al log». La 193 prohíbe registrar montos, igual que `CLAUDE.md:58`.
> - Evidencia:
>   - Una violación de `NOT NULL` en PostgreSQL trae los valores en el mensaje: `Detail: Failing row contains (123456.78, null)`.
>   - Con `spring.mvc.problemdetails.enabled=true`, Spring registra en WARN los datos rechazados: `rejected value [10.555]`, `rejected value [-0.01]`.
> - Consecuencia: cumplir la 174 al pie de la letra incumple la 193. El `revisor-seguridad` usa esas secciones como criterio.
> - Reemplazar la línea 174 por:
> ```
> | `500` | Fallo interno. Mensaje genérico; al log va el tipo de la excepción y dónde ocurrió, sin su mensaje, que puede traer montos |
> ```
> - Reemplazar la línea 193 por:
> ```
> - Los logs registran el `id` y el código de resultado, nunca saldos, embargos ni montos. Incluye los mensajes de validación y de excepciones que el framework registra por su cuenta.
> ```
>
> ## Menor
>
> **M1. Calendario y afiliación futura: la regla da un único resultado, pero faltan ejemplos que la protejan. `spec/spec.md:71`, `:215`, `:355` y `:357-361`**
> - Evidencia: probé reglas mal programadas. Estas pasan los 200 casos y los 32 ejemplos:
>   - exigir calendario aunque se radique hasta el día 25 (2030-03-10 daría `422` en vez de `201`);
>   - no exigir calendario si la fecha candidata cae en fin de semana (2022-12-30 daría 2023-01-02 en vez de `422`);
>   - faltar todos los festivos de 2023 o todos los de 2027;
>   - usar el valor absoluto de los meses con afiliación futura (B16).
> - Añadir a la tabla de RN-06, tras S11:
> ```
>       | S16 | 2026-03-10 | VI | 2027-06-01 | 1000.00 | 0.00 | 0 | 100 | R02 | 0 | - |
> ```
> - Añadir a la tabla de RN-08, tras S13:
> ```
>       | S17 | 2026-03-10 | ED | 2027-06-01 | 1000.00 | 0.00 | 500 | 100 | A00 | 100 | 2026-03-10 |
> ```
> - Añadir a la tabla de RN-10 y RN-11, tras S15:
> ```
>       | S18 | 2022-12-31 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2023-01-02 |
>       | S19 | 2023-04-30 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2023-05-02 |
>       | S20 | 2027-10-29 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2027-11-02 |
>       | S21 | 2030-03-10 | VI | 2020-01-01 | 1000.00 | 0.00 | 0 | 100 | A00 | 100 | 2030-03-10 |
> ```
> - Reemplazar las líneas 357-361 por:
> ```
>   Esquema del escenario: RN-11 Falta el calendario del año necesario
>     Dado una solicitud de vivienda que se aprobaría, radicada el <radicacion>
>     Cuando se envía el POST de simulaciones
>     Entonces la respuesta es 422
>     Y no se guarda ninguna simulación
>
>     Ejemplos:
>       | radicacion |
>       | 2022-12-30 |
>       | 2027-12-31 |
> ```
> - Ejecuté los 6 ejemplos nuevos con las reglas de la spec y los 6 cumplen. Con ellos y el caso 2022-12-30, las cinco reglas mal programadas fallan.
> - En la línea 71, cambiar «Si el año está fuera de 2023-2027» por «Si el año de una fecha candidata está fuera de 2023-2027». Añadir al final: «Una radicación hasta el día 25 y un rechazo no necesitan calendario.»
> - **Si se añaden**, hay 38 ejemplos con tabla de reglas en vez de 32. El «32» de `AI_LOG.md` (líneas 33 y 47) es histórico y puede quedarse.
>
> **M2. `motivo`: «2 caracteres» no dice cómo se cuentan, y un surrogate suelto rompe POST = GET. `spec/spec.md:181`**
> - Evidencia:
>   - `"\ud800"` da `201`. En PostgreSQL el POST devuelve `\uD800` y el GET devuelve `?`. En H2 coinciden, así que las pruebas no lo verían.
>   - Dos emojis caben en `VARCHAR(2)` de PostgreSQL, pero no en el de H2.
> - Reemplazar la línea 181 por:
> ```
> | `motivo` | Texto obligatorio de máximo 2 caracteres (`String.length()`). Vacío o en blanco se evalúa y da R01. Con caracteres de control o Unicode inválido (un surrogate suelto) se rechaza: PostgreSQL no los guarda tal cual |
> ```
>
> **M3. Ejemplo incompleto en X11. `spec/spec.md:44`**
> - Con saldo 1000 y embargo -1000 el máximo del RPG es 1800. «Aprueba 1500» solo es cierto si se pidieron 1500.
> - Reemplazar «aprueba 1500» por «aprueba hasta 1800».
>
> **M4. UUID abreviado. `spec/spec.md:170`**
> - `GET .../1-1-1-1-1` da `404` con R99, porque Java lo acepta como UUID. Según la spec sería `400`.
> - Reemplazar por: «El `{id}` de la consulta no es un UUID con su formato de 36 caracteres».
>
> ## Lo que la spec exige y Spring no da solo
> No son errores de la spec. Conviene pasarlo a quien implemente:
>
> 1. **Formato de error:** por defecto es `application/json`. `problemdetails.enabled=true` lo arregla para 400, 404, 405, 406 y 415, **pero no para el `500`**, que necesita un manejador propio.
> 2. **`100.0` como entero y `10.550` como 10.55:** `@Digits` los rechaza con `400`. Hay que validar por valor.
> 3. **`1E+2147483647`:** `@Digits` lo deja pasar y `setScale` termina en `500`. Hay que comprobar la magnitud antes de fijar la escala.
> 4. **Números entre comillas y `motivo: 12`:** por defecto dan `201`. Se corrige con `CoercionConfig` de Jackson.
> 5. **Fechas:** por defecto dan `201` con hora, como número (`20000` se lee 2024-10-04), como arreglo `[2026,3,10]`, con espacios y con años 0000, -0044 y +10000. Un formato estricto solo corrige la hora y el número; para lo demás hace falta un deserializador o una validación propia.
> 6. **Propiedades duplicadas y texto sobrante:** `STRICT_DUPLICATE_DETECTION` y `FAIL_ON_TRAILING_TOKENS`. Con ambos, dan `400`.
> 7. **`fechaCreacion`:** pasar un `Instant` a `setObject` funciona en H2 y **falla en PostgreSQL**. Hay que usar `OffsetDateTime`.
> 8. **`V\u0000`:** H2 lo guarda y PostgreSQL falla. La validación debe estar en la API.
> 9. **Decimales de más:** ambas bases redondean `10.555` a `10.56` sin avisar.
> 10. **`Location`:** `URI.create` con la ruta relativa da lo que pide la spec.
>
> ## Cifras obtenidas
> - **RPG literal:** 200/200, con 36 festivos cargados.
> - **Spec:** 191/200. Difieren C024, C030, C034, C061, C080, C109, C115, C170 y C188.
> - **`diferencias-aceptadas.csv` y tabla de la sección 7:** valores exactos. El comparador de la skill da 191 coincidencias, 9 diferencias declaradas y 0 problemas.
> - **Gherkin con datos de reglas:** 32 ejemplos, 0 errores.
> - **Contradicciones:** X1, 4 casos ($15.220.000); X2, 5; X3, 21 de $1, lista idéntica; X4, 5, lista idéntica.
> - **Paridades alternativas de la sección 9:** 170, 186, 167, 195 y 196, todas correctas.
> - **Orden de validación:** los 24 órdenes pasan los 200 casos; solo el de la spec pasa el Gherkin. Umbrales de 7 a 12 meses pasan los dorados.
> - **RPG contra spec, 200.000 entradas aleatorias y de límite:** 180.143 iguales, 17.204 por X1, 155 por X2, 2.498 por X12 y **0 sin explicar**.
> - **Festivos:** 36 + 53, sin solape. Los cinco años coinciden con el calendario colombiano calculado por algoritmo.
>
> ## Revisado sin hallazgos
> - Reglas RN-01 a RN-13 y las líneas del RPG que citan: condiciones, orden, truncado, precisión y valores en rechazos.
> - Tabla de casos borde: la columna de dorados y los conteos (50 de B12, C015/C104/C185 de B9, R02 con 6 meses o menos).
> - Coherencia entre spec, ADR, `AI_LOG.md`, `CLAUDE.md` y skill: no quedan textos que den algo por pendiente o confirmado por el negocio. La línea 32 del ADR («Si el panel pide…») es condicional y sigue siendo válida.
> - Tipos, nulos y normalización: el POST y el GET coinciden en H2 y en PostgreSQL, salvo M2. Una `V2` con el esquema de la sección 4 migra en ambos sobre el esqueleto.
> - Reto 1 del README: reglas numeradas, modelo de datos, códigos, casos borde, Gherkin, contradicciones con la fuente que manda y su razón, y preguntas. Completo.
>
> ## No verificado
> - **PostgreSQL 16 exacto:** usé un contenedor desechable de PostgreSQL 17.12, con una imagen que ya estaba en el equipo y sin descargar nada. Ya está detenido y eliminado.
> - **RPG real:** no hay compilador; el comportamiento sale de mi lectura del código y de los 200 casos.
> - **CI:** no lo ejecuté.
> - **Implementación completa:** el experimento prueba el framework y la persistencia con un controlador mínimo, no las reglas en Java.
>
> No modifiqué nada en el repositorio.
>
> ## Scripts
> Todos en `<ruta local>`:
> - `<ruta local>`: RPG literal, spec, variantes, Gherkin, aleatorios y calendario.
> - `<ruta local>`: reglas mal programadas y salida para el comparador.
> - `<ruta local>`: lo mismo con los ejemplos nuevos.
> - `<ruta local>`: experimento Spring Boot. Las respuestas HTTP están en sus archivos `target\salida-*.txt`.
> - `<ruta local>` y `<ruta local>`: registros con la evidencia de I3 y de PostgreSQL.
