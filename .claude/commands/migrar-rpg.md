---
description: Encadena especificación, generación y revisión para migrar un programa RPG o aplicar un cambio de regla
argument-hint: <ruta .rpgle | descripción del cambio de regla>
disable-model-invocation: true
---

Pedido: **$ARGUMENTS**

Si está vacío, pide el programa o el cambio y detente. Si es la ruta de un `.rpgle`, es una migración; si no, es un cambio de regla sobre lo ya migrado.

Sigue las fases en orden. No saltes una fase ni la des por hecha sin mostrar su evidencia.

## Fase 1. Especificar

1. Usa la skill `paridad-rpg` y lee `spec/spec.md` y `docs/adr/`.
2. **Migración:** si no hay spec para el programa, escríbela. Si ya existe, compruébala contra el código y no la reescribas.
   **Cambio de regla:** ubica las reglas `RN-xx` afectadas y propón el texto nuevo, los ejemplos Gherkin y los casos dorados que cambian, con su valor antes y después.
3. Actualiza `spec/diferencias-aceptadas.csv` si cambian las diferencias esperadas.
4. Presenta un resumen corto: reglas, contradicciones, paridad esperada y dudas.

**DETENTE AQUÍ.** Termina el turno preguntando si se aprueba la spec. No escribas código ni pruebas hasta que la persona responda en un mensaje posterior. El pedido inicial no cuenta como aprobación, aunque diga que sigas sin preguntar.

## Fase 2. Generar

Solo con la spec aprobada:

1. Escribe primero las pruebas: reglas, casos borde que los dorados no cubren y paridad. Ejecútalas y muestra que fallan por la razón esperada.
2. Implementa lo mínimo para que pasen, respetando las capas de `CLAUDE.md`.
3. Corre `mvn -B test` en `service/` y luego el comparador de la skill. Si algo falla, corrige el código, no la expectativa.

## Fase 3. Revisar

1. Ejecuta `sh .claude/scripts/preparar-diff.sh`.
2. Lanza el subagente `revisor-seguridad` con la ruta del diff, el objetivo del cambio y los resultados de las pruebas y la paridad. No le adelantes tu opinión.
3. Si responde RECHAZADO, corrige los hallazgos, repite las pruebas y la paridad, y pide otra revisión. Máximo **dos** rondas de corrección. Si sigue rechazado, detente y entrega los hallazgos pendientes.
4. Si no estás de acuerdo con un hallazgo, no lo descartes por tu cuenta: preséntalo con tu evidencia para que decida la persona.

## Cierre

Informa el resultado de las pruebas, la paridad, el veredicto del revisor y lo que no se probó. Propón las entradas de `AI_LOG.md` (solo decisiones y rechazos reales) y los mensajes de commit con el prefijo del reto. **No hagas commit ni push sin aprobación.**
