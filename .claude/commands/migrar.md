---
description: Encadena especificación, generación y revisión para una regla o cambio del servicio
argument-hint: <regla o cambio, por ejemplo "RN-01 a RN-04" o "agregar tope por motivo">
---

Trabaja este alcance: **$ARGUMENTS**

Si está vacío, pregunta qué regla o cambio se va a trabajar y detente. Sigue las etapas en orden y no
pases a la siguiente si la anterior no cumple su condición de salida.

## 1. Especificar

- Lee `spec/spec.md` y ubica las reglas, casos borde y criterios del alcance.
- Si el alcance viene del RPG, contrasta la regla con `legacy/` usando la skill `paridad-rpg`.
- Si el cambio no está especificado, propón primero la edición de `spec/spec.md` con regla numerada y
  criterio en Gherkin, y espera aprobación.
- Si el cambio rompe la paridad de algún caso dorado, dilo con la lista de casos antes de continuar.

**Salida:** cada regla del alcance tiene número, criterio de aceptación y fuente.

## 2. Generar

- Escribe primero las pruebas a partir de los criterios y comprueba que fallan por la razón esperada.
- Implementa lo mínimo para que pasen, respetando las capas de `CLAUDE.md`.
- Ejecuta las pruebas del alcance y luego `mvn -B verify`.
- Si se tocó una regla del dominio y ya existe la prueba de paridad, ejecútala según `paridad-rpg`.

**Salida:** pruebas en verde con su resultado real. Está prohibido desactivar o relajar una prueba.

## 3. Revisar

- Lanza el subagente `revisor-seguridad` sobre el cambio. Entrégale el alcance, no tu opinión.
- Contrasta cada hallazgo con el código. Corrige los válidos y vuelve a la etapa 2.
- Si descartas un hallazgo, anota la razón.

**Salida:** sin criterios de rechazo abiertos.

## 4. Cerrar

- Actualiza `reports/paridad.md` si hubo ejecución de paridad o deuda nueva.
- Registra en `AI_LOG.md` las decisiones y los hallazgos descartados.
- Resume qué cambió, los resultados de las pruebas y lo que quedó pendiente.
- Propón los commits con el prefijo del reto. No hagas commit ni push sin autorización.
