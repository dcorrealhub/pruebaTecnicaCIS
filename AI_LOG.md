# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | Paridad del 100 % con el legado, incluidos sus defectos conocidos | La migración no debe cambiar resultados sin una decisión de negocio. El legado y los casos dorados coinciden en 200 de 200 |
| R1 | Las diferencias con las reglas de negocio quedan como mejoras propuestas M1 a M6, sin implementar | Permite aprobar y medir cada corrección por separado. Detalle en `spec/spec.md`, sección 6 |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| R1 | Corregir en la migración los embargos mayores que el saldo y los festivos vencidos (191 de 200), y rechazar importes negativos | Se debe garantizar el funcionamiento del legado al 100 %; las correcciones van como propuestas | El modelo de análisis sin correcciones coincide en 200 de 200 casos |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

- R1: medir cada contradicción contra los 200 casos con un script de análisis desechable (no versionado), una variante por regla, en lugar de confiar solo en la lectura del RPG.

## Errores del agente detectados

- R1: el script de análisis cargó 1 festivo del legado en vez de 36, porque un comentario del RPG también contiene `**CTDATA FES`. El 200/200 inicial no lo delataba: la tabla solo cubre 2023-2024 y los casos son de 2025-2026. Lo detectó el propio agente al revisar el conteo; se corrigió y se repitió la medición.

## Transparencia

- Al clonar se descargaron ramas de otros candidatos. El agente vio sus nombres y algunos títulos de commits (uno mencionaba "191 en paridad y 9 divergencias"), pero no abrió sus archivos. Las cifras de `spec/spec.md` salen de una medición propia.
