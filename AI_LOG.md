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

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Trabajar sobre `main` y hacer ahí el commit `R1: 📝docs(MAIN): add RETCES01 specification` | Los 4 retos van en mi rama, sin commits ni push a `main` | `git status` y `git log origin/main..main`: sin commits míos en `main`. Trabajo en `prueba/saul-echeverri` |
| R1 | Dar por lista la primera versión de la spec | Pedí la evidencia y los casos de cada contradicción, los 9 casos distintos por id y las reglas pendientes del panel marcadas | Simulación en Python de las reglas de la spec: 191/200, con exactamente esos 9 casos |
| R3 | Dar por buena la prueba «los logs no llevan montos», que solo enviaba una petición válida | El revisor de seguridad halló que, en DEBUG, Spring registra el valor que rechaza al leer el JSON | Tres loggers fijados en INFO y pruebas en TRACE con valores rechazados. Sin la corrección, la prueba falla |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

-
