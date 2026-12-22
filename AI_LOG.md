# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Embargo mayor que el saldo: rechazar con R03 en vez de replicar el `%ABS` del RPG. Cambia 4 casos. | El parche de 2016 evitaba una caída, no era una regla de negocio, y aprueba dinero que el afiliado no tiene. La IA planteó las opciones y yo elegí. |
| R1 | Usar el calendario de festivos de `docs/` y no la tabla del RPG. Cambia 5 casos. | Código y documento coinciden en la regla; la tabla venció en 2024. La IA planteó las opciones y yo elegí. |
| R1 | Truncar el máximo, como el RPG, y no redondear al peso más cercano. | Es lo que se paga hoy. Redondear cambiaría 21 casos por 1 peso. Yo elegí; queda como pregunta al negocio. |
| R1 | Antigüedad por meses calendario, como el RPG, y no por año cumplido. | "Un año" es ambiguo en el documento. Exigirlo exacto rechazaría 5 casos hoy aprobados. Yo elegí; queda como pregunta al negocio. |
| R1 | Aceptar una paridad esperada de 191/200, con 9 diferencias explicadas. | Los casos dorados son la salida del legado e incluyen sus defectos. Es consecuencia de las dos primeras decisiones. |
| R1 | Contrato propuesto por la IA: R01 a R04 responden 201, R99 es un 404, un año sin festivos da 422 y los saldos negativos dan 400. | El legado no define una API. Un rechazo es un resultado válido, y un calendario faltante no debe pasar en silencio. |
| R2 | Arquitectura limpia con enfoque hexagonal, dominio primero, CQRS y SOLID como reglas en `CLAUDE.md`. | Lo definí yo: separa consultas de mutaciones y mantiene las reglas de negocio independientes del framework. |
| R2 | Skill enfocada en paridad y en pruebas unitarias fuertes. | Lo definí yo: el dorado no cubre R03, R99 ni varios casos borde, así que la paridad sola no basta. |
| R2 | El bloqueo de secretos corre en Claude Code y también como pre-commit de git. | Propuesta de la IA: un hook solo de Claude Code no cubre los commits hechos desde la terminal. |
| R2 | Declarar las 9 diferencias aceptadas en `spec/diferencias-paridad.csv`. | Propuesta de la IA: el comparador falla ante cualquier diferencia que no esté declarada. |
| R3 | Separar la lectura de la escritura también en los puertos: `RepositorioSimulaciones` guarda y `LectorSimulaciones` consulta. | Propuesta de la IA para cumplir CQRS: la consulta no pasa por las reglas del dominio. |
| R3 | No convertir tipos en la entrada: un número como texto o una fecha con hora responden 400. | Pedí validar tipos y formatos. Por defecto Jackson los convierte en silencio. |
| R3 | Corregir tres hallazgos de `revisor-seguridad`: límite del cuerpo, `no-store` y causa del error en el log. | La IA los verificó con pruebas que fallaban antes de la corrección. |
| R4 | Rechazar el PR #1 de auditoría. | La IA lo recomendó y yo lo confirmé: expone una credencial publicada, permite leer y borrar la base sin autenticarse y no audita las simulaciones. |
| R4 | Separar en `reviews/pr-auditoria.md` lo que encontré yo, el agente y el asistente. | Encontré cuatro hallazgos: dependencia de infraestructura, usuario sin columna, contraseña en el perfil dev y prueba desactivada. El agente también los reportó. |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R2 | Subagente revisor enfocado en paridad (`revisor-paridad`). | Prioricé la seguridad: el agente quedó como `revisor-seguridad`, y la paridad la cubre la skill. | El agente tiene lista OWASP y 8 criterios de rechazo. En R3 revisó el servicio: 2 hallazgos medios y 3 bajos. |
| R2 | Hook que bloqueara commits con secretos **o con pruebas en rojo**. | Lo limité a secretos, un foco único. Las pruebas las exigen `/migrar-regla` y CI. | 9 pruebas automáticas y un bloqueo en vivo con un token falso, desde Claude Code y desde git. |
| R3 | `revisor-seguridad` pidió no registrar el id de la simulación en el log. | La IA propuso descartarlo y yo lo confirmé: el id es lo que permite rastrear una simulación y el log no lleva montos. El riesgo de fondo es la falta de autenticación. | Una prueba comprueba que el log no contiene montos, saldos ni valores recibidos. |
| R4 | `revisor-seguridad` calificó como baja la dependencia de `application` hacia `infrastructure`. | La IA propuso subirla a media y yo lo confirmé: incumple una regla de arquitectura del proyecto. | Al integrar el PR con el servicio, `ArquitecturaTest` falla. |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

- R1: antes de escribir la especificación, pedir un modelo ejecutable del RPG y correrlo contra los 200 casos. Permitió medir cuántos casos cambia cada contradicción y decidir con datos.
- R1: la IA presenta cada contradicción con opciones e impacto, y la decisión la tomo yo.
- R1: verificar con un script que las tablas de la especificación coinciden con `golden/casos.csv`.
- R2: pedirle a la IA que pruebe el arnés en vivo y no solo que lo escriba: un token falso para el hook y resultados alterados a propósito para el comparador.
- R3: introducir errores a propósito y ver si las pruebas fallan. La paridad sola dejó pasar 2 de 12; las unitarias detectaron los 12.
- R3: darle al agente revisor el alcance, no las conclusiones. Encontró que un texto de varios MB se cargaba en memoria antes de validarse.
- R4: ejecutar los ataques en una base desechable, no solo leer el código. El borrado de la auditoría por inyección pasó de probable a confirmado.
- R4: el hook de secretos bloqueó un commit por un falso positivo en la transcripción. En vez de evadirlo, la IA corrigió el patrón e hizo que la exportación censure con el mismo criterio del bloqueo, con pruebas.
