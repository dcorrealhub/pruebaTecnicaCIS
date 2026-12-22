# Reporte de paridad — RETCES01

Lo genera `ParidadGoldenTest`; no se edita a mano.

| Modo | Casos leídos | Festivos cargados | Coinciden | Difieren |
| --- | ---: | ---: | ---: | ---: |
| legado | 200 | 36 | 200/200 | 0 |
| objetivo | 200 | 89 | 191/200 | 9 |

## Diferencias en modo legado

Ninguna.

## Diferencias en modo objetivo

| Caso | Esperado (golden) | Obtenido | D-xx |
| --- | --- | --- | --- |
| C024 | A01 / 7755000 / 2026-05-01 | A01 / 7755000 / 2026-05-04 | D-02 |
| C030 | A00 / 31824000 / 2026-06-29 | A00 / 31824000 / 2026-06-30 | D-02 |
| C034 | A00 / 2612000 / 2025-08-08 | R03 / 0 / sin fecha | D-01 |
| C061 | A00 / 6877000 / 2026-06-19 | R03 / 0 / sin fecha | D-01 |
| C080 | A01 / 17963000 / 2026-11-02 | A01 / 17963000 / 2026-11-03 | D-02 |
| C109 | A00 / 48942000 / 2025-06-30 | A00 / 48942000 / 2025-07-01 | D-02 |
| C115 | A01 / 2559000 / 2026-06-29 | A01 / 2559000 / 2026-06-30 | D-02 |
| C170 | A00 / 1420000 / 2026-02-17 | R03 / 0 / sin fecha | D-01 |
| C188 | A00 / 4311000 / 2026-09-01 | R03 / 0 / sin fecha | D-01 |

## Causas

- **D-01:** Embargos mayores o iguales al saldo: se rechaza. El legado usa el valor absoluto y aprueba.
- **D-02:** La valoración salta festivos vigentes. La tabla del legado termina en 2024.
