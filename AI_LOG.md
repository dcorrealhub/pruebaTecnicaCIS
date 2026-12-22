# AI_LOG — bitácora de trabajo con IA

Registra aquí, a medida que avanzas, cómo trabajaste con los agentes. Breve y honesto: se valora más un rechazo bien explicado que una lista larga.

## Decisiones clave

| Reto | Decisión | Por qué |
| --- | --- | --- |
| R1 | El servicio replica el legado y sus defectos se reportan como deuda técnica en `reports/paridad.md` | Corregirlos es una decisión de negocio posterior a la migración (ADR 0001) |
| R1 | `R01` a `R04` responden 201 y se guardan; no son errores HTTP | El legado también los graba como resultado |
| R1 | El `POST` devuelve solo el `id`; el resultado se lee con el `GET` | Separación CQRS |

## Salidas de la IA que rechacé

| Reto | Qué propuso la IA | Por qué la rechacé | Cómo lo verifiqué |
| --- | --- | --- | --- |
| Arranque | Afirmó que el esqueleto no tenía clase principal y que `mvn verify` fallaría | Era falso: su búsqueda de archivos estaba limitada en profundidad | `mvn -B verify` pasó con 1 prueba en verde |
| R1 | Especificación con tres defectos corregidos (embargo, antigüedad y festivos), hecha a petición mía | Cambié de criterio: la migración no debe cambiar reglas de negocio; quedan como deuda técnica | Cruce de `golden/casos.csv`: las correcciones cambiaban 14 de los 200 casos |

## Correcciones manuales al código

| Archivo | Qué cambié a mano | Por qué no lo hizo el agente |
| --- | --- | --- |
| | | |

## Prompts o patrones que funcionaron

-
