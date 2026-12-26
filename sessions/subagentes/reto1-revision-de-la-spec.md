# Subagente: revisión independiente del Reto 1

Transcripción de una sesión de Claude Code, con hora de Colombia. Qué se conservó y qué se quitó está en `README.md` de esta carpeta.

## Encargo inicial, escrito por Claude · 08:57:38

> Eres revisor independiente. Revisa el entregable del Reto 1 de una prueba técnica (migrar un programa RPG a Spring Boot) y di si está listo para commit. Responde en español.
>
> Carpeta: `` (rama `candidato/jose-osorio`, cambios sin commit).
>
> A revisar: `spec/spec.md`, `docs/adr/0001-desviaciones-del-legado.md` y `AI_LOG.md` (mira `git diff` para ver qué se agregó a la plantilla).
> Fuentes: `README.md` (qué exige el Reto 1 y las reglas generales), `legacy/RETCES01.rpgle`, `legacy/RETCESPF.dds`, `docs/reglas-negocio.md`, `docs/festivos-colombia-2025-2027.csv`, `golden/casos.csv`, y el esqueleto `service/` para compatibilidad (pom, migraciones, configuración).
>
> Límites:
> - Solo lectura: no edites nada del proyecto, no hagas commit, push, fetch ni pull.
> - No mires `main` remoto, ramas, PR ni comentarios de GitHub: contienen soluciones de otros candidatos y las reglas lo prohíben. Tampoco abras nada en el scratchpad de la sesión salvo tu carpeta nueva, ni transcripciones ni carpetas de notas de otras sesiones. Si necesitas ver algo así, dilo y no lo abras.
> - Scripts propios solo en `<ruta local>` (créala). Usa `python -I`. Cada script debe terminar en alrededor de un minuto; lanza en paralelo las comprobaciones independientes.
>
> Qué comprobar, con evidencia:
> 1. Cobertura: cada cosa que el README pide para el Reto 1, punto por punto.
> 2. Lee primero el RPG y deriva las reglas por tu cuenta, antes de leer la spec. Luego compáralas: condiciones, orden de evaluación, truncados, tipos y precisión, fechas, valores en rechazos.
> 3. Escribe un simulador propio de lo que dice la spec y otro literal del RPG, y ejecútalos contra los 200 casos. Compara el total y los identificadores exactos de las diferencias con lo que la spec declara. Verifica también las listas de casos afectados y los impactos de paridad que declare para las alternativas.
> 4. Ejecuta todos los ejemplos Gherkin con datos contra tu simulador de la spec. Comprueba que los que citan un caso dorado tienen los mismos datos de entrada que el CSV.
> 5. Contradicciones: que estén todas las que existen entre código, documento y casos, con evidencia correcta y fuente que manda justificada. Busca las que falten.
> 6. Consistencia interna entre spec, ADR y bitácora: cifras, identificadores, decisiones, referencias a archivos y enlaces.
> 7. Contrato REST y modelo de datos: completos, sin ambigüedad para quien construya el Reto 3, y compatibles con el esqueleto.
> 8. Máximo 3 preguntas al panel, y que sean las que más cambian el resultado.
> 9. `AI_LOG.md`: afirmaciones que no puedas respaldar con los archivos (márcalas «por confirmar con el usuario»), datos personales o secretos. El repositorio es público.
>
> Distingue error objetivo de preferencia; no reportes estilo. No fuerces hallazgos: si algo está bien, dilo.
>
> Entrega:
> - Veredicto: LISTO, LISTO CON AJUSTES o NO LISTO.
> - Hallazgos de mayor a menor severidad (Bloqueante, Importante, Menor): archivo:línea, evidencia, por qué importa y corrección concreta.
> - Cifras que obtuviste: paridad literal, paridad de la spec, ids de diferencias, ejemplos Gherkin ejecutados y aprobados.
> - Qué revisaste sin hallazgos y qué no pudiste verificar.
> - Rutas de tus scripts.

## Claude · 08:57:40

Empiezo por las fuentes; la spec la leo después.

*Herramientas: PowerShell 1, Read 6.*

Reglas derivadas del RPG. Escribo el simulador literal antes de abrir la spec.

*Herramientas: Bash 2.*

Mi simulador cargó 0 festivos: el `split` cortó en el comentario que nombra la tabla, no en la tabla. El 200/200 anterior no vale; lo corrijo y repito. Después abro la spec.

*Herramientas: Bash 3.*

Literal válido: 36 festivos y 200/200. Escribo ahora el simulador de la spec, los ejemplos Gherkin, las variantes y un fuzz contra el RPG.

*Herramientas: Bash 1.*

Las cifras cuadran. Me falta probar el modelo de datos contra H2 (el perfil de pruebas), porque la spec exige que el GET devuelva el mismo cuerpo que el POST, y buscar datos sensibles.

*Herramientas: Bash 3.*

**Informe final:**

> ## Veredicto: LISTO CON AJUSTES
>
> No encontré bloqueantes. Las reglas, las cifras y los identificadores de la spec coinciden con lo que obtuve por mi cuenta. Antes del commit conviene corregir el hallazgo 1 y que el usuario confirme el 2. Los demás son menores.
>
> ## Hallazgos
>
> **Bloqueantes:** ninguno.
>
> ### Importantes
>
> **1. El criterio "GET devuelve el mismo cuerpo que el POST" falla con una implementación directa** (`spec/spec.md:154` y `:342`, por los tipos de `:97-98` y `:104`)
> - **Evidencia:** creé la tabla de §4.1 en H2 con `MODE=PostgreSQL` y JDK 21, e inserté y leí una fila.
>   - `fechaCreacion` cambió en 2 de 3 ejecuciones: `...43.761132100Z` al crear y `...43.761132Z` al leer. La columna guarda microsegundos y Java genera más precisión.
>   - `saldoDisponible` entra como `1000` y vuelve como `1000.00`.
> - **Por qué importa:** en el Reto 3 daría una prueba intermitente, porque a veces coincide.
> - **Corrección:** agregar en §4.1 o §5.1: «`fechaCreacion` se trunca a milisegundos antes de guardar y responder. Saldo y embargos se normalizan a 2 decimales. El POST responde con los valores ya normalizados».
>
> **2. `AI_LOG.md:14` y `:20` afirman cosas que los archivos no respaldan: por confirmar con el usuario**
> - «en las cuatro elegí la recomendada»: por confirmar.
> - «La propia IA lo detectó y lo corrigió»: por confirmar. Además, la fila está en "Salidas de la IA que rechacé", pero describe un error que detectó la IA, no un rechazo del candidato. Un evaluador puede notarlo.
> - La parte técnica sí es verosímil. Mi primer simulador cometió el mismo error (0 festivos, 200/200), y ningún caso dorado depende de los 36 festivos del RPG.
> - **Corrección:** que el usuario confirme ambas frases. Si no hubo un rechazo suyo en R1, mover la fila a "Prompts o patrones que funcionaron", o dejarla si él validó el descarte.
>
> ### Menores
>
> **3. Los pasos Gherkin no usan los datos de sus tablas** (`spec/spec.md:244-330`)
> - **Evidencia:** el paso es «Dado una solicitud del caso `<caso>`». Las columnas `radicacion`, `motivo`, `saldo` y demás no aparecen en ningún paso. Los `Cnnn` se pueden buscar en el CSV, pero los 15 `Snn` solo existen en esas tablas.
> - **Por qué importa:** si se automatiza con Cucumber, esos datos no llegan al paso. Leído por una persona, se entiende.
> - **Corrección:** «Dado una solicitud radicada el `<radicacion>` con motivo `<motivo>`, afiliación `<afiliacion>`, saldo `<saldo>`, embargos `<embargos>`, matrícula `<matricula>` y monto `<solicitado>`».
>
> **4. Faltan dos diferencias con el legado en la tabla 2.3** (`spec/spec.md:34-43`)
> - Son decisiones ya tomadas en §5.3 y RN-11, pero no figuran en la lista de diferencias:
>   - **Negativos:** el servicio responde `400`. El legado, con matrícula -500, da `A01` con monto -500. Con saldo 1000 y embargo -1000, aprueba 1500.
>   - **Año sin calendario:** el servicio responde `422`. El legado calcula igual: radicada el 2027-12-31, da 2028-01-03.
> - **Por qué importa:** el README pide marcar cada contradicción.
> - **Corrección:** agregar X11 y X12 remitiendo a §5.3 y RN-11. El `422` ya está en el ADR; los negativos no.
>
> **5. RN-11 es ambigua en el límite inferior del calendario** (`spec/spec.md:69`)
> - **Evidencia:** radicada el viernes 2022-12-30, si se revisa primero el año da `422`; si se revisa primero el fin de semana da 2023-01-02. Para 2027-12-31 ambas lecturas dan `422`.
> - **Corrección:** «Se exige cobertura para el año de cada fecha candidata, aunque sea sábado o domingo».
>
> ## Cifras obtenidas
>
> | Medida | Resultado |
> | --- | --- |
> | Paridad del RPG literal, con 36 festivos | **200/200** |
> | Paridad de la spec | **191/200** |
> | Diferencias | C024, C030, C034, C061, C080, C109, C115, C170, C188 (idénticas a §7, también en valores) |
> | Ejemplos Gherkin con datos | **32 ejecutados, 32 aprobados** |
> | Ejemplos que citan un caso dorado | 17, todos con entradas iguales al CSV |
> | X3, redondeo | 21 casos de $1 cada uno; la lista coincide |
> | X4, aniversario | C014, C018, C078, C132, C134; coincide |
> | Paridad si cambia P1 / P2 / ambas / P3 | 170 / 186 / 167 / 200; coincide |
> | Replicar solo X1 / solo X2 | 195 / 196 (la spec no lo declara; sirve si el panel responde distinto a cada parte de P3) |
> | Comparación aleatoria RPG contra spec, 150.000 entradas | 7.963 diferencias por X1, 208 por X2, 241 respuestas `422` y **0 sin explicar** |
>
> ## Revisado sin hallazgos
>
> - **Cobertura del Reto 1:** están las reglas numeradas, modelo de datos, códigos, casos borde, Gherkin, contradicciones con fuente que manda y preguntas.
> - **Reglas contra el RPG:** coinciden condiciones, orden R04→R01→R03→R02, truncado, precisión, fechas y valores en rechazos. Las referencias `Lnnn` y `§` que cita la spec son correctas.
> - **Casos borde:** se confirman los 50 casos de B12, los 3 de B9, los umbrales de 7 a 12 de B6, los 24 órdenes, los $15.220.000 de X1 y los 30 días de X4. Las filas marcadas "No" no aparecen en los casos dorados.
> - **Contradicciones:** X1 a X10 tienen evidencia correcta. La fuente que manda está justificada y se aplica de forma coherente.
> - **Festivos:** los 89 (36 + 53, sin solape) coinciden con un cálculo independiente de 2023 a 2027.
> - **Consistencia:** cifras, casos y decisiones cuadran entre spec, ADR y bitácora. Los enlaces relativos funcionan.
> - **Modelo y contrato:** las tablas se crean en H2 modo PostgreSQL, y aceptan motivo vacío y monto negativo. Son compatibles con el `pom.xml`, Flyway y los paquetes del esqueleto.
> - **Preguntas al panel:** son 3 y cubren las cuatro contradicciones que cambian casos dorados.
> - **Datos sensibles:** una búsqueda por patrones de correos, claves, tokens y rutas locales no encontró nada en los tres archivos.
>
> ## No verificado
>
> - **Conversación original:** no la abrí, por eso el hallazgo 2 queda por confirmar.
> - **PostgreSQL 16 real, `mvn verify` y gitleaks:** no los ejecuté. El modelo solo se probó en H2.
> - **GitHub:** no consulté `main` remoto, ramas, PR ni comentarios.
>
> No modifiqué el proyecto: `git status` muestra los mismos tres cambios que al empezar.
>
> ## Scripts
>
> - `<ruta local>` (RPG literal)
> - `<ruta local>` (spec y variantes)
> - `<ruta local>`
> - `<ruta local>`
> - `<ruta local>` (comparación aleatoria y festivos)
> - `<ruta local>` (negativos y límites del calendario)
> - `<ruta local>` (ida y vuelta en H2)
>
> Las salidas de `paridad.py`, `gherkin.py` y `fuzz.py` están en la misma carpeta, con extensión `.out`.
