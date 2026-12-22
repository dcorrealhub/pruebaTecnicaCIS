# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Rama `feature/RETCES01-felipecano`. La IA propuso un nombre más largo; el candidato lo ajustó. | Identifica el programa y al autor, y no se confunde con la rama del PR del reto 4. |
| R1 | Un rechazo de negocio (R01-R04) responde 201; datos mal formados, 400; id inexistente, 404 con R99. Propuesta de la IA, aprobada por el candidato. | Un rechazo es un resultado válido de la simulación, no un error de la petición. |
| R1 | Del flujo de trabajo previo del candidato solo se toman buenas prácticas generales. | El candidato propuso usarlo como base y luego limitó su alcance: el arnés debe ser propio de este repositorio. La IA ya había excluido sus skills y agentes en el plan. |
| R1 | Precedencia: casos dorados > código > documento. Hipótesis del candidato, confirmada con evidencia. | Las reglas del RPG simuladas dan 200/200; las del documento rompen casos (ADR 0001). |
| R1 | Replicar el legado en embargo, festivos, antigüedad y decimales (ADR 0001, opción A). Recomendación de la IA, aceptada por el candidato. | Una copia fiel permite que cualquier diferencia señale un error de la migración. |
| R2 | Tres skills, una por etapa: especificar, construir y verificar paridad. Propuesta de la IA, a quien el candidato delegó la cantidad. | El comando las encadena; ninguna queda sin uso. |
| R2 | Dos subagentes en lugar de uno: paridad y arquitectura, y seguridad. La IA había recomendado uno solo y cambió su propuesta. | Un foco claro por revisor y motivos de rechazo que no se mezclan. |
| R2 | Las validaciones del commit van en hooks de Git; el hook de Claude impide saltárselos. | También aplican a los commits hechos a mano. |
| R3 | Corregir embargo mayor que el saldo y festivos; conservar la antigüedad (ADR 0002). Decisión del candidato, que reemplaza en parte la opción A. | No aprobar dinero sin saldo ni valorar en festivos; las 9 diferencias quedan explicadas. |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Replicar el valor absoluto del embargo y los festivos desactualizados (ADR 0001, opción A). | Aprobaba dinero sin saldo y valoraba en festivos. Primero acepté la recomendación; la cambié en el Reto 3 (ADR 0002). | `ParidadTest`: cambian 4 casos por embargo y 5 por festivos, explicados en `reports/paridad.md`. |
| R1 | Las primeras preguntas al panel. | Pedí replantearlas para que no fueran obvias; la IA reconoció que dos se respondían leyendo el repositorio. | Las preguntas replanteadas tampoco quedaron bien: la revisión de negocio halló que una sugería la respuesta y que dos mezclaban preguntas. Se reescribieron (P-08). |
| R2/R3 | Skills y `/migrar` atados a Spring Boot, Maven y Flyway. | Pedí que no se limitaran a Spring Boot, tras una observación del reviewer. | El método quedó general y lo propio del stack está en `CLAUDE.md` (`docs/deuda.md`, DA-1). |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno registrado | El código y las pruebas los generó la IA bajo mi dirección | No aplica |

## Registro de peticiones

### P-01 · Plan de trabajo (arranque)

- **Petición:** Redacta un plan de trabajo a partir de las especificaciones de la prueba y tráelo para aprobación. Revisa el flujo de trabajo previo e indica qué no se ajusta a este repositorio.
- **Prompt mejorado:** leer el repositorio y el flujo previo en solo lectura, contrastar las hipótesis del legado con los 200 casos y proponer un plan por reto. *Añadido por la IA:* medir cuántos casos rompe cada regla del documento.
- **Resultado:** plan aprobado con ajustes en la rama y en el uso del flujo previo.
- **Evidencia:** script temporal, fuera del repositorio. Reglas del RPG: 200/200. Con la versión del documento: embargo 196, redondeo 179, antigüedad 195, festivos 195.

### P-02 · Reto 1, especificación

- **Petición:** Ajusta el plan con las decisiones sobre la rama, la API y el uso del flujo previo, propón hooks y límites para el repositorio según el README, e inicia el Reto 1.
- **Prompt mejorado:** producir `spec/spec.md` con cada regla atada a su línea de origen y un ADR de paridad, sin código de producción. *Añadido por la IA:* señalar qué ramas del código no prueban los casos dorados.
- **Resultado:** `spec/spec.md` y `docs/adr/0001-paridad-antes-que-correccion.md`, revisados después por el candidato, que aceptó el ADR 0001 (P-04).
- **Evidencia:** esqueleto compilado con `mvn verify`, 1 prueba en verde.
- **Verificado después (P-12):** los casos borde sin casos dorados tienen prueba automática y se comprobaron por HTTP. Lo esperado sale de leer el RPG, porque no hay un AS400 donde ejecutarlo.

### P-03 · Análisis de alternativas en el ADR

- **Petición:** Analiza en el ADR las alternativas válidas para cada decisión, con rigor y cautela en lo que se afirma, y preséntalas para que yo decida cuáles aceptar.
- **Prompt mejorado:** comparar por decisión las opciones reales, con recomendación y riesgo, y dejar la elección al candidato. *Añadido por la IA:* medir cada alternativa contra los 200 casos.
- **Resultado:** ADR 0001 reescrito con una decisión general y cuatro puntuales. Vuelve a estado "propuesto": la primera versión decía "aceptado" sin aceptación explícita del candidato.
- **Evidencia:** script temporal. Replicar 200/200; seguir el documento 167; corregir embargo, antigüedad y festivos 186.
- **Verificado después (P-09, P-10):** el servicio Java confirmó el 200/200 al replicar, los 4 casos del embargo, los 5 de festivos y los 21 del redondeo. El 167 y el 186 siguen siendo cifras del script.

### P-04 · Embargo mayor que el saldo (D-1)

- **Petición:** Analiza a fondo la decisión D-1 y dame tu opinión. Acepto la opción A; retoma los entregables del Reto 1 para cerrarlo.
- **Prompt mejorado:** examinar el valor absoluto del saldo neto, su origen y su efecto al crecer el embargo, y contrastar la especificación con lo que pide el reto. *Añadido por la IA:* contrastar la causa anotada en el comentario del programa.
- **Resultado:** ADR 0001 aceptado con D-1 ampliado. En la especificación, caso borde CB-17 y pregunta P-1 más precisa.
- **Evidencia:** cálculo con la fórmula del programa: con saldo de 10.000.000 y embargo de 30.000.000, el máximo es 18.000.000.
- **No verificado:** la causa real de la caída de 2016.

### P-05 · Reto 2, arnés de agentes

- **Petición:** Construye el arnés del repositorio según el Reto 2. Evalúa si convienen una o varias skills y uno o dos subagentes, y propón hooks convencionales y profesionales.
- **Prompt mejorado:** crear `CLAUDE.md`, skills, subagentes, comando, hooks y permisos propios, sin código del servicio. *Añadido por la IA:* hooks de Git además del hook de Claude y una prueba automática de cada bloqueo.
- **Resultado:** `CLAUDE.md`, 3 skills, 2 subagentes, el comando `/migrar` y hooks en `.githooks/` y `.claude/hooks/`, con permisos en `.claude/settings.json`.
- **Evidencia:** `bash .githooks/pruebas/probar.sh`, 22 de 22 comprobaciones. El comparador de paridad reconoce 200/200 con datos iguales y detecta las 3 diferencias introducidas a propósito. En la sesión real, el hook de Claude bloqueó un commit de prueba que intentaba saltarse los hooks de Git.
- **Verificado después (P-09 a P-11):** los revisores de seguridad y de paridad se usaron sobre el servicio y sobre el PR.

### P-06 · Revisión de CLAUDE.md

- **Petición:** Revisa la estructura de `CLAUDE.md` frente a lo que pide el README, mejórala si hace falta y evalúa si conviene "Antes de trabajar" o un árbol de archivos.
- **Prompt mejorado:** contrastar cada sección con el Reto 2 y corregir solo lo que falte, dentro de 150 líneas. *Añadido por la IA:* comprobar que las rutas citadas existan.
- **Resultado:** se conserva "Antes de trabajar" y se agrega un mapa breve por carpetas. También se agregan los códigos de resultado y una lista explícita de prohibiciones de seguridad.
- **Evidencia:** menos de 150 líneas y rutas principales comprobadas.

### P-07 · Segunda revisión del arnés

- **Petición:** Revisa de nuevo comandos, hooks, agentes y skills para confirmar que no haya discrepancias ni detalles importantes omitidos.
- **Prompt mejorado:** buscar fallos en el arnés, reproducir cada sospecha antes de corregirla y agregarla a la demostración. *Añadido por la IA:* comprobar que los revisores sirvan para una rama ajena.
- **Resultado:** el hook de Claude se podía rodear de dos formas (`-c core.hooksPath` y comandos de varias líneas) y bloqueaba un comando legítimo; corregido. Los revisores ahora leen archivos sin versionar y ramas ajenas, y sus criterios ya no comparten identificador con la especificación.
- **Evidencia:** los tres fallos del hook se reprodujeron antes de corregirlos. `bash .githooks/pruebas/probar.sh`, 25 de 25 comprobaciones.
- **Verificado después (P-09 a P-11):** se usaron los dos revisores, la skill `construir-servicio` y el comparador de paridad. `/migrar` no se ha ejecutado de principio a fin.

### P-08 · Revisor de reglas de negocio

- **Petición:** Crea un revisor que reciba todo el contexto del negocio, valide si las discrepancias del Reto 1 siguen vigentes y evalúe si las preguntas abiertas están pendientes y no son evidentes.
- **Prompt mejorado:** crear el subagente `revisor-negocio`, de solo lectura, conectarlo a `/migrar` y usarlo sobre este repositorio. *Añadido por la IA:* ejecutarlo sin darle conclusiones previas ni acceso a esta bitácora.
- **Resultado:** "lista con ajustes". Dos de las tres preguntas redactadas por la IA se reescribieron: una sugería la respuesta y ambas mezclaban dos preguntas. También apareció el caso borde CB-18 y dos incoherencias entre documentos.
- **Evidencia:** los hallazgos incorporados se comprobaron en las líneas citadas antes de proponerlos; el candidato aprobó los ajustes.
- **Limitación:** esta revisión la hizo un agente general con las instrucciones de `revisor-negocio`, porque el nuevo aún no había cargado en la sesión. El agente definitivo se usó después (P-14).

### P-09 · Reto 3, servicio con paridad

- **Petición:** Construye el microservicio replicando el legado, según el ADR 0001, y registra las discrepancias y deudas detectadas para revisarlas al cerrar el reto.
- **Prompt mejorado:** dominio puro con los 200 casos primero; después migración, JDBC, casos de uso y API. *Añadido por la IA:* una prueba que protege las capas, los 200 casos por HTTP contra PostgreSQL y errores introducidos a propósito para evaluar las pruebas.
- **Resultado:** servicio en `service/`, `reports/paridad.md` y `docs/deuda.md`.
- **Evidencia:** 91 pruebas en verde; 200/200 en el dominio y por HTTP con PostgreSQL 16. Las pruebas detectaron los 6 errores introducidos; uno de ellos pasaba los 200 casos dorados.
- **Qué falló la IA y cómo se detectó:** los dos revisores rechazaron la primera versión. `revisor-seguridad` encontró que `1e2147483647` pasaba la validación; se reprodujo con pruebas (error 500) y se corrigió. También se aceptaban un carácter nulo en el motivo y fechas como número o con hora.
- **Qué se descartó de los revisores:** pedir un `Clock` para `creada_en`, porque es un dato técnico que asigna la base y ninguna regla lo usa.
- **Verificado después (P-12):** la comparación con PostgreSQL ya se repite con un script y se agregó al pipeline (P-13). El RPG no se ejecutó.

### P-10 · Correcciones sobre el legado

- **Petición:** Rechaza con R03 el embargo mayor que el saldo, usa los festivos actualizados y conserva la antigüedad por año y mes como el legado. Documenta cada diferencia y revisa con rigor la concurrencia, la inyección SQL y la calidad de las migraciones. Corrige lo que esté al alcance y registra el resto como deuda.
- **Prompt mejorado:** cambiar solo RN-04, RN-05 y RN-15, con un ADR que reemplace las decisiones anteriores. *Añadido por la IA:* la prueba acepta diferencias por condición y no por identificador de caso.
- **Resultado:** 191/200 con 9 diferencias explicadas. La antigüedad se mantiene como el legado. La migración ahora impide guardar montos o fechas incoherentes con el código. Las skills ya no dependen de Spring Boot.
- **Evidencia:** 112 pruebas en verde. En PostgreSQL 16: migraciones aplicadas, 2.000 peticiones con 64 clientes simultáneos sin mezclar resultados y textos de inyección guardados como datos. Las pruebas detectaron 8 de 8 errores introducidos.
- **Revisión con los agentes:** ambos aprueban con observaciones. *Aceptado:* fijar las fechas exactas tras un festivo, proteger la capa web, restringir el motivo en `V2` y corregir documentos desactualizados. *Descartado:* el posible error 500 por un cero con exponente enorme, porque en PostgreSQL responde 201; y limitar el año 9999, sin efecto práctico.
- **Qué falló la IA y cómo se detectó:** generó mal el archivo de festivos; el servicio se negó a arrancar y las pruebas fallaron.
- **No verificado:** la prueba de carga fue corta y en un solo equipo; no mide capacidad real.

### P-11 · Reto 4, revisión del PR

- **Petición:** Contrasta mis hallazgos sobre el PR de auditoría con los de los agentes, resume o descarta según la evidencia y documenta la revisión.
- **Prompt mejorado:** lanzar los dos agentes en paralelo y separar lo que encontró cada quien. *Añadido por la IA:* comprobar los hallazgos ejecutando el PR en un clon desechable con PostgreSQL.
- **Resultado:** `reviews/pr-auditoria.md` pide cambios, con 17 hallazgos: 4 críticos, 8 altos y 5 medios o bajos.
- **Evidencia:** un `POST` manipulado borró filas aunque respondió 500, y otro devolvió datos de la base. Al integrar el PR con esta rama fallan 61 de 114 pruebas.
- **Qué corrigió el candidato:** la revisión afirmaba, también en su lista inicial, que el PR incumplía por no auditar simulaciones. La IA no había leído la descripción del PR. Esta dice que registra "cada consulta hecha por soporte". El incumplimiento real es que `/total` y las consultas fallidas no se registran; además, el título y la descripción no coinciden.
- **Publicación:** el candidato publicó en GitHub la revisión con Request changes y 11 comentarios sobre el diff.
- **Limitación:** el informe del agente de seguridad cita la lista del candidato; la comparación no es del todo independiente.
- **No verificado:** si la contraseña sigue vigente y cómo se comporta el pipeline de GitHub con este PR.

### P-12 · Evidencia de la API y supuestos

- **Petición:** Valida si falta algo por demostrar del Reto 3, con comandos y registros del `POST` y el `GET`, y revisa qué supuestos de la especificación ya se pueden confirmar.
- **Prompt mejorado:** ejecutar las peticiones contra el servicio con PostgreSQL y documentar solo lo observado. *Añadido por la IA:* un script repetible y una prueba para los supuestos S-4 y S-6, que no tenían.
- **Resultado:** `reports/probar-api.ps1`, una sección con imágenes de la salida en `reports/paridad.md` y los supuestos clasificados en confirmados, decididos y pendientes. S-5 quedó confirmado porque el programa y el documento coinciden; S-6, como decisión para esta entrega.
- **Comprobaciones cerradas:** los 200 casos por HTTP ya se repiten con `reports/probar-paridad.ps1` (191 iguales y los mismos 9 casos), y las 12 reglas sin casos dorados respondieron lo esperado con PostgreSQL.
- **No verificado:** el RPG no se ejecutó.
- **Evidencia:** 115 pruebas en verde y 11 peticiones con el resultado esperado. El candidato repitió las 11 en su terminal, con los mismos códigos, montos y fechas.
- **Qué falló la IA y cómo se detectó:** la primera versión del script mostraba los errores 400 y 404 como números; se vio al ejecutarlo. Además, la ejecución del candidato mostró un mensaje de validación en inglés, porque el idioma dependía del equipo; se reprodujo con una prueba y se fijó en español.

### P-13 · Pipeline

- **Petición:** Valida si el pipeline cumple el mínimo del README (build, pruebas y detección de secretos con gitleaks) y amplíalo según lo que pide la prueba.
- **Prompt mejorado:** conservar los trabajos existentes y agregar solo lo que demuestre la paridad. *Añadido por la IA:* ensayar los pasos localmente antes del push y ejecutar gitleaks sobre el historial.
- **Resultado:** el mínimo ya venía en el repositorio. Se agregó un resumen de paridad y el trabajo `paridad-postgresql`, que envía los 200 casos por HTTP y exige el mismo resultado que `ParidadTest`.
- **Evidencia:** ensayo local, 200 de 200 iguales a `ParidadTest`. gitleaks no encontró fugas en 33 commits, pero tampoco detectó la contraseña del PR (`docs/deuda.md`, DS-8).
- **Verificado después del push:** los tres trabajos terminaron en verde en [GitHub Actions](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/51111117221).

### P-14 · Validación final

- **Petición:** Valida punto por punto los Retos 1 a 4 frente al README, confirma que todo esté documentado y prepara el push.
- **Prompt mejorado:** comprobar cada requisito con un comando y no de memoria. *Añadido por la IA:* un contraste final con `revisor-negocio`, sin darle conclusiones.
- **Resultado:** requisitos cubiertos. El agente recalculó 191 y 9, sin errores en las reglas; se corrigieron tres imprecisiones de redacción.
- **Evidencia:** 115 pruebas en verde, todas las reglas y criterios citados en alguna prueba, bloqueos de los hooks demostrados y fuentes sin cambios. El detector de secretos bloqueó un commit de la IA por la contraseña efímera de `ci.yml`; se cambió por una variable, sin saltarlo.
- **Verificado después del push:** pipeline en verde (P-13).

## Prompts o patrones que funcionaron

Solicitudes mías que cambiaron el resultado. Están resumidas, no son citas:

| Solicitud | Qué produjo |
| --- | --- |
| Confirma la precedencia de las fuentes con evidencia. | La IA midió cada regla contra los 200 casos en lugar de confiar en su lectura: el programa coincide en 200 y el documento en 167. |
| Analiza alternativas en el ADR; yo decido cuáles acepto. | Opciones con su costo en casos dorados. Con esas cifras pude cambiar después dos decisiones (ADR 0002). |
| Revisa que las preguntas al panel no sean obvias y crea un revisor de reglas de negocio. | Un agente que leyó las fuentes sin conocer las conclusiones previas. Halló preguntas mal planteadas y un caso borde nuevo (CB-18). |
| Revisa otra vez los comandos, hooks, agentes y skills. | Se reprodujeron y corrigieron dos formas de saltarse el hook y un bloqueo indebido (P-07). |
| Sé muy veraz con la concurrencia y la inyección SQL; revisa si las migraciones son óptimas. | Pruebas con PostgreSQL, 2.000 peticiones simultáneas y restricciones nuevas en `V2`, separando lo demostrado de lo que no. |
| Contrasta mis hallazgos con los de los agentes y descarta según la evidencia. | Al ejecutar el PR apareció algo que ninguna lista traía: un `POST` sin autenticación borró filas. |
| Dime si queda alguna comprobación pendiente. | Los 200 casos por HTTP pasaron de un script temporal a `reports/probar-paridad.ps1`, y se comprobaron 12 reglas sin casos dorados. |

Patrones que repetiría:

- **Pedir que se distinga lo verificado de lo no verificado.** Obliga a mostrar evidencia y deja visibles los límites.
- **Ejecutar yo el resultado.** Al probar la API en mi terminal apareció un mensaje en inglés que las pruebas no detectaban.
- **Introducir errores a propósito.** Dos de ocho pasaban los 200 casos dorados y solo los detectaron las pruebas unitarias.
- **Probar el arnés sobre sí mismo.** El detector de secretos bloqueó su propio archivo por el nombre de una variable; se renombró sin relajar la regla.
