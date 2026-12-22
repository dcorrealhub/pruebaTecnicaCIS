# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Mandan el código legado y los casos dorados sobre el documento funcional | Coinciden entre sí en 200/200; el documento es de 2016 y está incompleto |
| R1 | Corregir el `%ABS` del neto (4 casos) y los festivos vencidos (5 casos) | Son defectos: aprueba sin saldo y valora en festivos. Paridad esperada 191/200 |
| R1 | Conservar el truncado y la antigüedad por meses del legado | Son ambigüedades, no defectos claros. Quedan como supuestos y preguntas al panel |
| R2 | El hook revisa todo el árbol de trabajo, no solo el stage, y bloquea si no puede verificar | En `git add . && git commit` el stage aún está vacío cuando corre el hook |
| R2 | El subagente revisor no tiene Bash | Con Bash podría modificar archivos. Recibe el diff en un archivo |
| R2 | El comparador de paridad es un solo archivo Java sin dependencias | Java 21 ya es requisito. Archivos y columnas llegan por argumento, así sirve para otras migraciones |
| R2 | Probar el hook con sesiones reales en clones temporales | Permite usar secretos falsos y pruebas rotas sin dejarlos en el historial. Un primer intento falló y dejó archivos de prueba en el stage de este repo; el hook impidió el commit y se limpiaron |
| R3 | Construir primero el dominio y la paridad, y revisar el resultado antes de la base de datos y la API | Un error en las reglas se detecta antes de construir encima |
| R3 | La paridad se mide por la API: `POST`, base de datos y `GET` | Cubre también la validación, el formato JSON y la persistencia. Usa H2 en memoria: nadie levanta una base a mano |
| R3 | Medir el efecto de D1, D3 y D4 en una copia temporal | Confirma que cada decisión del panel se cambia en un solo punto: 195, 170 y 186 iguales, como dice la spec |
| R3 | Probar el servicio empaquetado contra un PostgreSQL 16 desechable | H2 no demuestra que la migración y los tipos funcionen en la base real |
| R3 | Un error inesperado registra tipos y ubicación, no el mensaje | El mensaje de PostgreSQL puede incluir la fila con saldos y embargos |
| R4 | Pedir cambios en el PR 1 pese a la urgencia del cierre de mes | Expone una contraseña, permite inyección SQL y muestra datos personales. Detalle en `reviews/pr-auditoria.md` |
| R4 | Publicar 10 comentarios, en dos revisiones, y dejar los hallazgos menores como seguimiento | No distraer al autor de lo crítico. Al documentar, el agente avisó que faltaban dos obligatorios: validación de entrada y Spring en `application` |
| R4 | Reproducir los hallazgos en una copia temporal, con H2 y PostgreSQL 16 | El subagente solo lee. El borrado por `orden` quedó «por confirmar» y PostgreSQL lo confirmó |
| R1 a R4 | Usar otro chat de Claude como apoyo | Explicó conceptos, redactó prompts y mensajes de commit y PR, sugirió decisiones de la spec y revisó resultados. En R4 también leyó el diff por separado, llegó a los mismos hallazgos principales, redactó los comentarios y propuso las rebajas. En R4 no encontré hallazgos por mi cuenta: verifiqué, decidí qué publicar y pedí cambios |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Trabajar sobre `main` y hacer ahí el commit `R1: 📝docs(MAIN): add RETCES01 specification` | Los 4 retos van en mi rama. Después mezclé por error a `main` los PR 2 (R1) y 3 (R2) con el botón de GitHub, y no lo revertí | `git log origin/main`: están los merges `feb5ff3` y `b6a39c8`. R3 y R4 solo están en `prueba/saul-echeverri` |
| R1 | Dar por lista la primera versión de la spec | Pedí la evidencia y los casos de cada contradicción, los 9 casos distintos por id y las reglas pendientes del panel marcadas | Simulación en Python de las reglas de la spec: 191/200, con exactamente esos 9 casos |
| R3 | Dar por buena la prueba «los logs no llevan montos», que solo enviaba una petición válida | El revisor de seguridad halló que, en DEBUG, Spring registra el valor que rechaza al leer el JSON | Tres loggers fijados en INFO y pruebas en TRACE con valores rechazados. Sin la corrección, la prueba falla |
| R4 | Reportar `LocalDateTime.now()` en el handler de auditoría como hallazgo | La regla del reloj aplica al dominio, y esto es `application`. El propio agente lo marcó como descartable | Regla en `CLAUDE.md` y ubicación del archivo en el diff |
| R4 | Calificar como alta la consulta que escribe | Auditar accesos es válido; el problema es dónde se hace. La rebajé a media, a propuesta del otro chat | Lectura de `ConsultarAuditoriaHandler.java:23-28` en el diff |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguna en el código | — | — |

## Prompts o patrones que funcionaron

- Parar tras el dominio y la paridad, antes de la API: los errores de reglas se ven antes de construir encima.
- Pedir evidencia por cada hallazgo: archivo, línea y comprobación en el código.
- «No me atribuyas hallazgos»: obliga al agente a preguntar qué es mío en lugar de suponerlo.
