---
name: paridad-rpg-java
description: Verifica paridad de la migración RPG (RETCES01) a Java contra los casos dorados golden/casos.csv y genera reports/paridad-auto.md. Úsala tras cambiar reglas de cálculo, validaciones o fechas, o antes de entregar.
---

# Paridad RPG -> Java

1. Cargar `golden/casos.csv` (entradas + `esperado_codigo`, `esperado_monto_aprobado`, `esperado_fecha_valoracion`).
2. Ejecutar el sistema por cada caso (llamada HTTP al servicio o test) y volcar un CSV `actual` con columnas `caso_id,codigo,monto_aprobado,fecha_valoracion`.
3. Comparar código, monto aprobado y fecha de valoración:
   `python3 .claude/skills/paridad-rpg-java/paridad.py --golden golden/casos.csv --actual <actual.csv> --out reports/paridad-auto.md`
   (exit 1 si hay diferencias).
4. Revisar `reports/paridad-auto.md`. Nota: `reports/paridad.md` es el entregable redactado a mano; se escribe usando este reporte y el script nunca lo sobrescribe.
5. Clasificar cada diferencia: **bug de la migración** / **bug heredado del legado a replicar** (ver `legacy/RETCES01.rpgle`) / **doc desactualizado** (`spec/spec.md`, `docs/`).

## Checklist de rarezas RPG
- packed(13:0) trunca, no redondea.
- `%abs` en el neto.
- Orden de las validaciones (la primera que falla define el código).
- Fecha en rechazos: RPG deja `0001-01-01`, golden la deja vacía; se normaliza en la comparación.
- Ramas sin cobertura en golden (R03, R99): requieren pruebas propias.
- Festivos 2025-2027 desde `docs/festivos-colombia-2025-2027.csv`.
- Meses de antigüedad calculados por año/mes (no por días).
