# Perfil de migración: RETCES01

Las rutas son relativas a la raíz del repositorio. Si este perfil contradice la spec, manda la spec.

## Insumos

| Insumo | Ubicación |
| --- | --- |
| Golden (200 casos) | `golden/casos.csv` |
| Spec y decisiones | `spec/spec.md` (§2 reglas, §3 decisiones) |
| Prueba de paridad | `ParidadGoldenTest` en `service/src/test/java` |
| Reporte generado | `service/target/paridad.md` |
| Reporte versionado | `reports/paridad.md` |

La prueba de paridad se construye en R3. Mientras no exista, el procedimiento termina en el paso 1.

## Columnas del golden

- Entrada: `caso_id`, `fecha_radicacion`, `motivo`, `fecha_afiliacion`, `saldo_disponible`, `valor_embargos`,
  `valor_matricula`, `monto_solicitado`.
- Esperado: `esperado_codigo`, `esperado_monto_aprobado`, `esperado_fecha_valoracion` (vacía en rechazos).

## Comando

Requiere un JDK 21 en `JAVA_HOME`.

```bash
cd service && mvn -B verify
```

Para actualizar el reporte versionado, desde la raíz:

```bash
cp service/target/paridad.md reports/paridad.md
```

## Modos

| Modo | Esperado | Festivos que debe cargar |
| --- | --- | --- |
| legado | 200/200 | 36 (tabla del programa, 2023-2024) |
| objetivo | 191/200 | 36 del programa + los de `docs/festivos-colombia-2025-2027.csv` (53) |

## Diferencias intencionales (solo modo objetivo)

| D-xx | Caso | Obtenido que predice la decisión |
| --- | --- | --- |
| D-01 | C034, C061, C170, C188 | `R03`, monto 0, sin fecha |
| D-02 | C024 | código y monto del golden; fecha 2026-05-04 |
| D-02 | C030 | código y monto del golden; fecha 2026-06-30 |
| D-02 | C080 | código y monto del golden; fecha 2026-11-03 |
| D-02 | C109 | código y monto del golden; fecha 2025-07-01 |
| D-02 | C115 | código y monto del golden; fecha 2026-06-30 |

## Huellas de defectos conocidos

Medidas al aplicar cada error sobre las reglas del legado; sirven para orientar el diagnóstico.

| Síntoma | Casos afectados | Causa probable |
| --- | --- | --- |
| Monto 1 peso por encima | 21 (p. ej. C001) | Redondea en vez de truncar (RN-07) |
| Fecha posterior solo con radicación día 25 | 7 (p. ej. C020) | Corte incluye el día 25 (RN-12) |
| `R02` donde se esperaba aprobación | 5 (p. ej. C014) | Antigüedad calculada al día (RN-05) |
| Fecha movida en fines de semana antes del corte | 38 (p. ej. C003) | Exige día hábil siempre (RN-12) |
| `R03` donde el legado aprueba | 4 (C034) | Política objetivo usada en modo legado (RN-04) |
| Fecha un día hábil después en 2025-2026 | 5 (C024) | Calendario objetivo usado en modo legado (RN-13) |

## Lo que el golden no cubre

Estos casos necesitan prueba unitaria propia; la paridad no dice nada sobre ellos: `R99`, saldo neto
exactamente 0, `ED` con matrícula 0 o con menos de 12 meses, monto y motivo inválidos a la vez y afiliación
posterior a la radicación.
