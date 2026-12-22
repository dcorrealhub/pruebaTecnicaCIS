# Reporte de paridad — RETCES01 → retiros-parciales

> Generado por `GoldenParityTest` el 22/12/2026 09:36. No editar a mano.

| Métrica | Valor |
|---|---|
| Casos dorados | 200 |
| Coinciden en código, monto y fecha | **191** (95,5%) |
| Diferencias aceptadas (explicadas en la spec) | 9 |
| Diferencias no explicadas (defectos) | **0** |
| Modo legado (interruptores del ADR 0001 en `true`) | 200/200 (prueba `paridadModoLegado_coincide200de200`) |

## Resultado por código esperado

| Código | Casos | Coinciden |
|---|---|---|
| A00 | 78 | 72 |
| A01 | 109 | 106 |
| R01 | 6 | 6 |
| R02 | 4 | 4 |
| R04 | 3 | 3 |

## Diferencias aceptadas

| Caso | Campo | Legado (dorado) | Java | Contradicción |
|---|---|---|---|---|
| C024 | fecha_valoracion | 2026-05-01 | 2026-05-04 | C-04 |
| C030 | fecha_valoracion | 2026-06-29 | 2026-06-30 | C-04 |
| C034 | codigo | A00 | R03 | C-01 |
| C034 | monto_aprobado | 2612000 | 0 | C-01 |
| C034 | fecha_valoracion | 2025-08-08 | (vacía) | C-01 |
| C061 | codigo | A00 | R03 | C-01 |
| C061 | monto_aprobado | 6877000 | 0 | C-01 |
| C061 | fecha_valoracion | 2026-06-19 | (vacía) | C-01 |
| C080 | fecha_valoracion | 2026-11-02 | 2026-11-03 | C-04 |
| C109 | fecha_valoracion | 2025-06-30 | 2025-07-01 | C-04 |
| C115 | fecha_valoracion | 2026-06-29 | 2026-06-30 | C-04 |
| C170 | codigo | A00 | R03 | C-01 |
| C170 | monto_aprobado | 1420000 | 0 | C-01 |
| C170 | fecha_valoracion | 2026-02-17 | (vacía) | C-01 |
| C188 | codigo | A00 | R03 | C-01 |
| C188 | monto_aprobado | 4311000 | 0 | C-01 |
| C188 | fecha_valoracion | 2026-09-01 | (vacía) | C-01 |

### Justificación

- **C-01**: Embargos > saldo: el legado usa %abs (parche contra MCH1210, 2016) y aprueba sobre dinero embargado. Se corrige a R03 (D-01).
- **C-04**: La tabla de festivos del RPG termina en 2024: el legado valora en festivos. Se usa el calendario vigente (D-02).

Ambas decisiones son reversibles por configuración (`retiros.paridad.neto-absoluto`, `retiros.paridad.festivos-legado`) y están pendientes de confirmación del negocio (P-01, P-02).

## Diferencias no explicadas

Ninguna.

## Coincidencias que dependen de decisiones de la spec

- **C-02 (truncamiento)**: 21 casos A01 coinciden porque se trunca, como el legado. Redondeando, diferirían en $1.
- **C-03 (meses de calendario)**: C014, C018, C078, C132 y C134 coinciden porque la antigüedad ignora los días. Con "un año completo" serían R02.
- Si el negocio cambia esas reglas (P-03), estos casos pasarán a ser diferencias aceptadas.
