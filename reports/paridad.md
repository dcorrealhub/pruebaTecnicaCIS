# Reporte de paridad — RETCES01 frente al servicio

Fecha: 2026-12-22. Fuentes: `golden/casos.csv` (200 casos), `spec/spec.md` y `spec/diferencias-paridad.csv`.

## Resultado

| Clase | Casos |
| --- | --- |
| Coinciden en código, monto y fecha | **191** |
| Difieren por una decisión documentada | **9** |
| Difieren sin explicación | **0** |

La paridad estricta es del 95,5%. No es 100% a propósito: el dorado es la salida del legado e incluye dos defectos que el servicio no repite.

| Verificación | Coinciden | Documentadas | Fallas |
| --- | --- | --- | --- |
| Reglas de dominio (`ParidadLegadoTest`) | 191 | 9 | 0 |
| API con POST y GET sobre H2 (`SimulacionesApiTest`) | 191 | 9 | 0 |
| Servicio ejecutándose contra PostgreSQL 16, por HTTP (manual) | 191 | 9 | 0 |

## Diferencias

### D1 — El embargo supera el saldo (4 casos)

| Caso | Saldo | Embargos | Dorado | Servicio |
| --- | --- | --- | --- | --- |
| C034 | 129823063.35 | 214520042.24 | A00, 2612000, 2025-08-08 | R03, 0, sin fecha |
| C061 | 116672394.99 | 154145661.07 | A00, 6877000, 2026-06-19 | R03, 0, sin fecha |
| C170 | 143174167.33 | 190476329.23 | A00, 1420000, 2026-02-17 | R03, 0, sin fecha |
| C188 | 152605572.93 | 187877814.95 | A00, 4311000, 2026-09-01 | R03, 0, sin fecha |

**Causa:** el RPG calcula `%ABS(saldo - embargo)` (línea 116). Se agregó en 2016 para evitar la caída MCH1210, y convierte una deuda en saldo.

**Decisión:** manda el documento funcional, sección 3.4: sin saldo después de embargos, R03.

**Impacto:** el legado aprueba 15.220.000 pesos en estos cuatro casos a afiliados sin saldo neto.

### D2 — La fecha de valoración cae en festivo (5 casos)

| Caso | Radicación | Dorado | Servicio | Motivo |
| --- | --- | --- | --- | --- |
| C024 | 2026-04-30 | 2026-05-01 | 2026-05-04 | Día del Trabajo y fin de semana |
| C030 | 2026-06-26 | 2026-06-29 | 2026-06-30 | San Pedro y San Pablo |
| C080 | 2026-10-30 | 2026-11-02 | 2026-11-03 | Todos los Santos |
| C109 | 2025-06-27 | 2025-06-30 | 2025-07-01 | Sagrado Corazón / San Pedro y San Pablo |
| C115 | 2026-06-26 | 2026-06-29 | 2026-06-30 | San Pedro y San Pablo |

El código y el monto coinciden en los cinco.

**Causa:** la tabla de festivos del RPG solo tiene 2023 y 2024, y los casos son de 2025 y 2026.

**Decisión:** código y documento coinciden en la regla (siguiente día hábil); lo vencido son los datos. Se usa `docs/festivos-colombia-2025-2027.csv`.

## Comportamientos del legado que se conservan

El documento dice algo distinto, pero no hay evidencia de que el comportamiento actual sea un error. Se preguntan al negocio.

| Tema | Legado y servicio | Documento | Casos que cambiarían |
| --- | --- | --- | --- |
| D3 Redondeo del 90% | Trunca a pesos | Al peso más cercano | 21, por 1 peso cada uno |
| D4 Antigüedad en vivienda | 12 meses por año y mes, sin contar el día | Mínimo un año | C014, C018, C078, C132, C134 |
| D5 Calamidad (CA) | R01 | En evaluación | C083, C113, C123 |

## Lo que el dorado no prueba

Una paridad perfecta no detectaría errores en estos puntos, por eso tienen pruebas propias:

- **R03 y R99:** ningún caso dorado los produce.
- **Embargo igual al saldo** y **motivos en minúscula**.
- **Precedencia** cuando una solicitud incumple varias reglas.
- **Año sin calendario de festivos:** el servicio responde 422; el legado supone que no hay festivos.
- **Montos o saldos fuera de los límites** del archivo RETCESPF.

Para medir la fuerza de las pruebas se introdujeron 12 errores deliberados, como cambiar `<=` por `<` o truncar por redondear. Las pruebas unitarias detectaron los 12; la paridad por sí sola, 10. Los dos que no vio fueron el embargo igual al saldo y el motivo en minúscula.

## Cómo reproducirlo

```bash
cd service && mvn -B verify && cd ..
python3 .claude/skills/paridad-rpg-java/scripts/comparar_paridad.py \
  --dorado golden/casos.csv \
  --actual service/target/paridad/resultados.csv \
  --diferencias spec/diferencias-paridad.csv
```

El build falla si aparece una diferencia no declarada, si cambia el valor de una declarada o si una declarada deja de ocurrir.
