# ADR 0001 — Fuente de verdad cuando el legado contradice al documento

Fecha: 2026-12-22. Estado: aceptada, pendiente de confirmación del negocio.

## Contexto

`RETCES01`, el documento funcional de 2016 y los casos dorados se contradicen. Los casos dorados son la salida del programa actual, por lo que también contienen sus defectos.

## Decisión

Manda el comportamiento actual del legado, salvo que sea un defecto demostrable. Se corrigen dos:

- Embargo mayor que el saldo: se rechaza con R03 en vez de aprobar sobre el valor absoluto.
- Festivos: se usa `docs/festivos-colombia-2025-2027.csv` en vez de la tabla vencida. Si falta el calendario de un año, la simulación falla de forma explícita.

El truncamiento y la antigüedad por meses calendario se conservan.

## Alternativas descartadas

- **Replicar el legado por completo:** 200/200, pero aprueba retiros sin saldo y valora en festivos.
- **Seguir el documento por completo:** cambia 33 casos, varios por interpretaciones que el negocio no ha confirmado.

## Consecuencias

- La paridad esperada es 191/200. La prueba exige que las 9 diferencias sean exactamente las documentadas en `spec/spec.md`.
- El calendario de festivos necesita un responsable y debe ampliarse antes de finales de 2027.
