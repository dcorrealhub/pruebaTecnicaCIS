# ADR 0001 — Fuente de verdad para la migración de RETCES01

- **Estado:** Aceptado (sujeto a las respuestas P-01 a P-03 del panel)
- **Fecha:** 2026-12-22

## Contexto
Tres fuentes describen el comportamiento: el código RPG, el documento funcional (2016) y 200 casos dorados. Los casos dorados coinciden 200/200 con el código y solo 167/200 con el documento.

## Decisión
1. El **código y los casos dorados** definen el comportamiento a migrar (paridad).
2. Se **corrigen** dos comportamientos que el propio código muestra como no intencionales:
   - `%abs` en el saldo neto, un parche contra la caída MCH1210 que aprueba retiros sobre embargos: se aplica **R03**.
   - Tabla de festivos vencida en 2024: se usa el **calendario vigente**.
3. Ambas correcciones quedan detrás de propiedades de configuración (`retiros.paridad.neto-absoluto`, `retiros.paridad.festivos-legado`), con el comportamiento corregido por defecto.

## Consecuencias
- Paridad esperada: 191/200, con 9 diferencias explicadas en `reports/paridad.md`.
- Si negocio ordena replicar el legado, basta con cambiar la configuración, sin tocar el código.
- El documento funcional debe actualizarse (R04, truncamiento, meses de calendario).
