# R3 · Índice de sesión de Codex

## OBS-04 · Selección nativa recuperada en PROMPT-009

[R3-codex.jsonl](R3-codex.jsonl) contenía inicialmente 17 mensajes en UTF-8. SHA-256 local
`6CCC11C73F465500D32407A5EC05B97327BF65BD52CE7462AABEFC0600CEE5C5`.
Origen en el archivo local de sesiones Codex del 2026-12-29. El rollout de las
20:18:16 aporta diez mensajes hasta la línea 412, respuesta de implementación previa
a PROMPT-009. El de las 20:18:49 aporta siete hasta la línea 114, cierre independiente.
Se agrupan por extracción, con hora y línea originales para reconstruir el orden.
La selección conserva la petición de implementación, autorización de ambas correcciones,
avances, respuesta y revisiones. Se excluyeron referencias locales a adjuntos,
el plan extenso con rutas, instrucciones internas, contexto automático, herramientas
y registros crudos. El prompt de planificación adjunto se identifica en el índice.
La auditoría actual se registra en la bitácora. Filtrado de rutas y términos sensibles
y revisión de patrones de credenciales sobre la selección. Es una captura parcial.

Transcripción parcial saneada, 29 de diciembre de 2026, hora local del entorno de ejecución.
Rama `feature/especificacion-retiros`, base `4dfade0`. Corte tras la tercera verificación y revisión independiente.
Se omiten transcripciones anteriores, rutas de usuario, valores del entorno, adjunto extenso de planificación,
contenido de las fuentes, cambios completos de archivos y salida repetitiva de herramientas.
Los textos entre comillas invertidas en las intervenciones son fragmentos literales.

## PROMPT-007 · Planificación

- Candidato, extracto del adjunto — «Autorizo exclusivamente la planificación técnica de R3.»
- Codex, extracto — «Recomiendo que el POST reciba solo `idSolicitud` y que el GET consulte el último resultado de esa misma solicitud.»
- revisor-paridad, síntesis — Pendiente de explicitar precedencia y diferencia entre solicitud pendiente y rechazo.
- Codex — Se incluyeron las condiciones en la matriz RN/DEC y la propuesta HTTP.

## Implementación solicitada después de la planificación

- Candidato — «Please implement the plan.»
- Codex — «Tomo tu mensaje como autorización de construcción de PROMPT-008 con el contrato por clave propuesto.»
- Codex — «La primera ejecución en PostgreSQL completó los 200 casos con coincidencia en código, monto y fecha, tanto en la respuesta como en la fila almacenada.»
- Herramienta — Desde service/ se ejecutó `mvn -B verify`. Primera ejecución 35 pruebas. Segunda ejecución tras añadir error técnico y consultar metadatos JDBC, extracto de Maven y Surefire con saltos de línea normalizados.

```text
SHA-256 golden/casos.csv 02c6ec421824d939ddc45e8d391b549f7f9bcf481a52eb45a2477fc4a30f22b0
Motor de paridad PostgreSQL 16.16 (Debian 16.16-1.pgdg13+1)
Paridad IDs=200 intentados=200 completados=200 codigo=200 monto=200 fecha=200 completos=200 diferencias=0 errores=0 omitidos=0
[INFO] Tests run: 36, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  50.257 s
```

- revisor-paridad, extractos de la revisión estática independiente — «Una clave con `U+0000` puede llegar a JDBC y producir un error técnico en PostgreSQL.» «Una transacción externa puede ocultar la pérdida de `@Transactional` en el comando.»
- Codex — Se solicitó decisión específica sobre los dos hallazgos medios en el paso 7 del arnés.

## Correcciones autorizadas y corte previo a PROMPT-009

- Candidato — «Autorizar ambas correcciones, repetir verify y revisión independiente (recomendado).»
- Codex — Se excluyeron controles en las dos rutas. La prueba ejecutó el comando sin transacción envolvente, verificó el aislamiento desde otra conexión e indujo un fallo posterior a la escritura.
- Herramienta — Tercera ejecución de `mvn -B verify` desde service/ con PostgreSQL 16.16. Extracto con saltos de línea normalizados.

```text
Paridad IDs=200 intentados=200 completados=200 codigo=200 monto=200 fecha=200 completos=200 diferencias=0 errores=0 omitidos=0
[INFO] Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  47.333 s
```

- revisor-paridad — «SIN BLOQUEANTES · Ambos hallazgos cerrados.» El revisor inspeccionó los tres archivos corregidos y recibió las cifras del orquestador.
- Corte previo a PROMPT-009 tras revisión local, con CI remota y aceptación humana pendientes. Se omiten los avisos de instrumentación Java y el diagnóstico esperado del JSON inválido.

## Actualización PROMPT-009

El corte de 38 pruebas corresponde a la implementación previa. La auditoría añadió
la confirmación desde otra conexión. Última ejecución local de 39 pruebas exitosas,
33,167 s y 200/200 en PostgreSQL 16.16. El revisor emitió SIN BLOQUEANTES y pidió
distinguir ambos cortes. Se actualizaron este índice y el informe de paridad.

## PROMPT-010.2 · Entrega independiente

El candidato verificó con asistencia de ChatGPT la huella anterior, aceptó la implementación
local y autorizó commits y push solo en feature/especificacion-retiros. CI pendiente.
La selección parcial suma 18 mensajes al incorporar la respuesta de auditoría PROMPT-009
del rollout 20:18:16, línea 509. Se omitieron líneas con rutas locales y referencias
sensibles, adjuntos e instrucciones internas. Las decisiones posteriores constan en AI_LOG.md.
SHA-256 local de los 18 mensajes en UTF-8
`32800E831E74EE8442CE6A02451FD7FF0B6C0B4F558A433985244719B39D693B`.

## PROMPT-010.2 y PROMPT-010.3 · Validación remota de la rama independiente

El push de feature/especificacion-retiros publicó 9e04abb (dominio), 66b10cd (comando,
consulta y REST), 1d59239 (paridad y CI) y e89b5d2 (auditoría). El candidato aceptó
el resultado funcional de [52664217982](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52664217982)
sobre e89b5d2249af0def7a292db5e4a0023935c47835. Java 21, PostgreSQL 16.16 obligatorio,
Maven verify exitoso en 22,077 s, 39 pruebas exitosas y 200/200 en código, monto, fecha
y registro completo. Cero fallos, errores, diferencias u omisiones. Descarga verificada
de Surefire (5 TXT y 5 XML) y JaCoCo (96/100 líneas y 54/56 ramas).

La ejecución falló en Gitleaks, salida 1. Checkout v4 con fetch-depth 0 obtuvo todas las
ramas y etiquetas. Se identificó Gitleaks 8.30.1 por el digest de la imagen del trabajo.
En laboratorio detect ejecutó git log con --full-history --all por defecto. El registro
remoto informó 161 commits y 124 detecciones frente a 11 commits alcanzables desde e89b5d2.
Los tres SHA distintos observados (28fb6ac, 8bb54c0 y 6554d61) quedaron fuera de git rev-list
de la entrega. Las líneas de commit sumaron 125 referencias para 124 detecciones informadas.
La procedencia individual y la naturaleza de cada coincidencia quedan sin certificar.

El candidato autorizó en PROMPT-010.3 conservar profundidad cero y evaluar exclusivamente
el SHA de cada evento y todos sus ancestros. CI comprueba HEAD contra GITHUB_SHA y rechaza
clones superficiales. --log-opts="--full-history -m HEAD" incluye diferencias de merges
contra cada padre. Se conservan reglas, sesiones, redacción y fallo ante hallazgos.
En el HEAD inicial Docker examinó 11 commits sin detecciones, incluidos base y R0–R3.
En un repositorio efímero sin red detectó un marcador sintético retirado del segundo commit
de una sesión ficticia (dos commits examinados, una detección, salida 1).
Al preparar la corrección, la nueva CI seguía pendiente. Integración con main fuera de alcance.

Selección parcial ampliada a 21 mensajes. Se agregaron respuestas nativas del rollout
20:18:16, líneas 546, 575 y 674 (PROMPT-010, 010.1 y 010.2). Corte en 674.
Se excluyeron líneas sensibles, adjuntos, herramientas y contexto interno. PROMPT-010.3
se documenta en la bitácora. Huellas SHA-256 de R3-codex.jsonl
- LF versionado: C69C6A02F470EB0DC180027C4B1333CFEA59524D99F2DCCD3C21A9DD9F596477
- CRLF local: DCA317EE77B1011E265A4020EB9E156287E1F59FA4302763333FDD0A5F271AE6

## Cierre de integración continua de R3

El commit 6ec456055fde85da5ef2e0d78daed9e548af0438 superó la
[ejecución 52665925926](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52665925926)
por push en 42 segundos (02:49:29–02:50:11 UTC del 30 de diciembre de 2026).
Ambos trabajos concluyeron con éxito. Gitleaks examinó 12 de 12 commits alcanzables
sin hallazgos. Java 21 y mvn -B verify dieron BUILD SUCCESS en 10,438 s con PostgreSQL
16.16 real y REQUIRE_POSTGRES=true. Las 39 pruebas pasaron sin fallos, errores u omisiones.
Los 200 IDs únicos se completaron y coincidieron en código, monto, fecha y registro.
El SHA-256 del golden coincide con el local. Descarga comprobada de Surefire 18205383517
(5 TXT y 5 XML) y JaCoCo 18205069378 (HTML, XML y CSV, 96/100 líneas y 54/56 ramas).

R3 completado en la entrega independiente para el SHA indicado. La ejecución original
fallida queda registrada. La verificación del último commit documental se entrega en
la respuesta final para evitar una cadena de commits. La selección nativa permanece
en 21 registros hasta PROMPT-010.2. Este cierre es una anotación de Codex basada en
los logs de Actions. La compatibilidad con main sigue fuera del alcance aceptado.
