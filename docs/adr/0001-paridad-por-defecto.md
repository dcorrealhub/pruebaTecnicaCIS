# ADR 0001 — Conservar el legado y reportar sus defectos como deuda técnica

- Fecha: 22/12/2026
- Estado: aceptado

## Contexto

`RETCES01` contradice al documento funcional en varios puntos (ver `spec/spec.md`, sección 7). Algunos son
defectos: aprueba retiros cuando el embargo supera el saldo, acepta vivienda antes de cumplir el año y
valora en festivos desde 2025. Los casos dorados registran esos resultados como la salida actual.

## Decisión

El servicio replica el legado, incluidos sus defectos. Cada uno se documenta en el apartado de deuda
técnica de `reports/paridad.md`, con evidencia y acción sugerida, para que el negocio decida después.

## Alternativa evaluada

**Corregir los tres defectos en la migración.** Se especificó y se descartó: habría cambiado 14 de los 200
casos y mezclado la migración con cambios de negocio que nadie ha aprobado.

## Consecuencias

- La paridad se mide contra los 200 casos, sin excepciones.
- Los defectos siguen vigentes en el servicio nuevo. DT-01 aprueba dinero sobre un saldo que no existe y
  debe decidirse antes de una salida a producción.
- Cada regla con deuda queda aislada en el dominio, para corregirla después sin tocar las demás.
