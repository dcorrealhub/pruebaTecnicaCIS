# ADR 0001: fuente de verdad y defectos del legado

- **Estado:** aceptado, sujeto a la respuesta del panel sobre D1
- **Fecha:** 2026-12-22

## Contexto

`RETCES01.rpgle` y los 200 casos dorados coinciden entre sí. El documento funcional de 2016 los contradice en varios puntos. Dos comportamientos del legado son defectos:

- **D1:** `%ABS` convierte un neto negativo en positivo y aprueba retiros sin saldo.
- **D2:** la tabla de festivos termina en 2024 y fija fechas de valoración en días festivos.

## Decisión

El legado manda, salvo en D1 y D2, que se corrigen. Las demás diferencias con el documento (truncado y antigüedad por meses) conservan el comportamiento del legado como supuesto, hasta que el panel responda.

## Consecuencias

- La paridad esperada es 191/200, no 200/200. Las 9 diferencias se explican en `reports/paridad.md`.
- La prueba de paridad compara contra una lista cerrada de diferencias. Una diferencia nueva la hace fallar.
- `golden/casos.csv` no se modifica.
- El calendario de festivos es un dato con vigencia. Si falta el año necesario, el servicio devuelve un error y no valora.
- Si el panel decide replicar D1, cambian la regla RN-03 y 4 diferencias esperadas.
