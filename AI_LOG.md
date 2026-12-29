# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Si los embargos igualan o superan el saldo, se rechaza con R03 | Está explícito en `docs/reglas-negocio.md` (3.4). El legado usa `%abs` y aprueba 4 casos sin saldo |
| R1 | El máximo se redondea al peso más cercano | Está explícito en `docs/reglas-negocio.md` (sección 4). El legado trunca |
| R1 | Un año de antigüedad se cuenta por aniversario exacto | El documento dice "mínimo un año" sin precisar cómo contarlo. Es una decisión propia; el legado resta meses sin mirar el día |
| R1 | Se usa el calendario de festivos 2025-2027 | Supuesto propuesto por la IA, incluido en la especificación: la tabla del legado solo cubre 2023-2024 |
| R1 | Se aceptan 33 diferencias frente a `golden/casos.csv`, todas identificadas | Son consecuencia de las cuatro decisiones anteriores. Detalle en `spec/spec.md`, sección 7 |
| R2 | `CLAUDE.md` resume lo crítico y remite a `spec/spec.md`, que manda si hay contradicción | Evita mantener las reglas en dos lugares |
| R2 | La skill de paridad exige transcribir las diferencias desde la especificación, nunca desde la salida del servicio | Impide que un defecto se acepte solo como diferencia esperada |
| R2 | El subagente revisor se enfoca en seguridad OWASP | La paridad ya la cubre la skill, y el mismo revisor sirve para el PR del reto 4 |
| R2 | `/desarrollar` se detiene si falta o cambia una regla, y nunca hace commit sin aprobación | La especificación va antes que el código y la persona conserva la decisión |
| R2 | El hook revisa todo lo pendiente, no solo lo preparado, y bloquea si él mismo falla | Corre antes del comando, así que no vería archivos preparados y confirmados en un mismo paso |
| R3 | Construir primero el dominio y la paridad, y dejar endpoints y persistencia para otra ejecución | Propuesta de la IA: demuestra las reglas antes de exponerlas y mantiene los commits pequeños |
| R3 | El calendario se empaqueta como copia del CSV de `docs/`, con una prueba que exige que sean iguales | Propuesta de la IA: `docs/` no viaja en el JAR y así la copia no puede desactualizarse sin aviso |
| R3 | Se corrigieron los dos hallazgos del subagente revisor | Un decimal con exponente negativo enorme gastaba CPU, y el motivo no tenía límite de longitud. Cuatro pruebas fallaban antes de corregir y pasan después |
| R3 | Los años fuera de 0001 a 9999 y los caracteres de control en el motivo responden 400 | Interpretación de la IA de "formato o rango inválido": Java los acepta, pero no el tipo fecha del legado ni PostgreSQL |
| R3 | Los errores inesperados no registran el mensaje de la excepción, solo tipo, `SQLState` e identificador de incidente | Propuesta de la IA: PostgreSQL incluye en ese mensaje la fila rechazada, con los montos |
| R3 | Un cuerpo de más de unos 8 KB responde 400 | Hallazgo del subagente: sin límite, solicitudes enormes podían agotar la memoria. Se usó 400 porque la especificación no define 413 |
| R3 | La tabla guarda `creado_en`, y la especificación lo define | Hallazgo bajo del subagente que aprobé: la fecha de radicación la envía el cliente y no sirve como rastro |
| R3 | El límite de tasa queda para el gateway | Hallazgo bajo del subagente, aceptado como pendiente de despliegue |
| R4 | Pedir cambios en el PR de auditoría, no rechazarlo | La necesidad es válida y los problemas se pueden corregir. Lo que más me preocupa es que se puedan modificar datos desde una consulta SQL y la contraseña expuesta |
| R4 | El job de secretos analiza solo el historial de la rama que se construye (`--log-opts=HEAD`) | Propuesta de la IA que aprobé: en el repositorio compartido fallaba por 124 hallazgos de la rama de otra persona. En un clon con todas las ramas, el comando corregido pasa y sigue detectando un secreto ficticio agregado a la rama |
| R3 | Un JSON con un campo repetido, texto sobrante o una fecha en forma de arreglo responde 400 | Fallas que la IA encontró al probar el servicio real en una revisión final: la primera daba 500 y las otras dos se aceptaban. Las pruebas nuevas fallaban antes de corregir |
| R3 | La afiliación posterior a la radicación y el saldo neto de centavos quedan como preguntas P4 y P5 | Ni el documento ni la especificación los resuelven. Se conserva el comportamiento del legado hasta que el negocio decida |

Las decisiones de R2 las propuso la IA y yo las aprobé antes de cada commit.

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Que mandaran los casos dorados y se conservaran los defectos del legado para lograr la paridad | El documento funcional ya definía los embargos y el redondeo | La IA simuló las reglas nuevas contra los 200 casos: 167 coinciden y 33 cambian por causas conocidas |
| R4 | El subagente calificó como media el documento en los logs y la identidad falsificable | La sesión principal propuso subirlos a alta y estuve de acuerdo: uno expone datos personales y el otro invalida la auditoría | En una copia aislada, el documento salió completo en el log y se aceptó un usuario suplantado |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| Ninguno | No hubo correcciones manuales: todo el código salió de Claude Code | No aplica |

## Prompts o patrones que funcionaron

- **R1, leer antes de construir:** pedir primero un recorrido de solo lectura con mapa, reglas y conflictos permitió decidir antes de escribir la especificación.
- **R1, contrastar con datos:** simular el RPG contra los casos dorados (200 de 200) mostró qué casos cambia cada contradicción.
- **R2, probar que el control falla cuando debe:** el script de paridad y el hook se probaron también con entradas malas (caso alterado, secreto simulado, prueba fallida), no solo con las correctas.
- **R2, comprobar el hook en vivo:** además de las 13 pruebas en una copia, se intentó un comando prohibido inofensivo y Claude Code lo bloqueó.
- **R3, revisión independiente:** el subagente encontró dos defectos que las 55 pruebas iniciales no detectaron. Además, dos de esas pruebas aceptaban motivos que contradecían la especificación.
- **R3, probar contra la base real:** las pruebas de la API usan H2, así que también se ejecutaron contra un PostgreSQL 16 temporal, además de llamar al servicio real por HTTP.
- **R4, ejecutar además de leer:** la inyección se dedujo leyendo el código y luego se probó en una copia con PostgreSQL temporal: un `DELETE` en `orden` vació la tabla. El primer intento no compiló por un error de la IA en su propia prueba.
